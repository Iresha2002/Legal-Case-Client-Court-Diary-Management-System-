package com.legal.diary_backend.service;

import com.legal.diary_backend.dto.DocumentResponse;
import com.legal.diary_backend.entity.Document;
import com.legal.diary_backend.entity.DocumentType;
import com.legal.diary_backend.entity.LegalCase;
import com.legal.diary_backend.entity.User;
import com.legal.diary_backend.exception.ResourceNotFoundException;
import com.legal.diary_backend.repository.DocumentRepository;
import com.legal.diary_backend.repository.DocumentTypeRepository;
import com.legal.diary_backend.repository.LegalCaseRepository;
import com.legal.diary_backend.repository.UserRepository;
import com.legal.diary_backend.security.AuthenticatedUser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DocumentService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "doc", "docx", "jpg", "jpeg", "png");
    private static final long MAX_FILE_BYTES = 10L * 1024L * 1024L;

    private final DocumentRepository documentRepository;
    private final DocumentTypeRepository documentTypeRepository;
    private final LegalCaseRepository legalCaseRepository;
    private final UserRepository userRepository;
    private final CaseService caseService;
    private final ActivityHistoryService activityHistoryService;
    private final Path storageRoot;

    public DocumentService(
            DocumentRepository documentRepository,
            DocumentTypeRepository documentTypeRepository,
            LegalCaseRepository legalCaseRepository,
            UserRepository userRepository,
            CaseService caseService,
            ActivityHistoryService activityHistoryService,
            @Value("${app.documents.storage-dir:./uploads/documents}") String storageDir
    ) {
        this.documentRepository = documentRepository;
        this.documentTypeRepository = documentTypeRepository;
        this.legalCaseRepository = legalCaseRepository;
        this.userRepository = userRepository;
        this.caseService = caseService;
        this.activityHistoryService = activityHistoryService;
        this.storageRoot = Paths.get(storageDir).toAbsolutePath().normalize();
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> listDocumentsForCase(Long caseId, AuthenticatedUser currentUser) {
        caseService.verifyCaseAccess(caseId, currentUser);
        return documentRepository.findByLegalCase_IdOrderByUploadedAtDescIdDesc(caseId).stream()
                .map(DocumentResponse::from)
                .toList();
    }

    @Transactional
    public DocumentResponse uploadDocument(
            Long caseId,
            MultipartFile file,
            String documentTypeName,
            String customFileName,
            AuthenticatedUser currentUser
    ) {
        caseService.verifyCaseAccess(caseId, currentUser);
        LegalCase legalCase = legalCaseRepository.findById(caseId)
                .orElseThrow(() -> new ResourceNotFoundException("Case not found."));
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Choose a file to upload.");
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw new IllegalArgumentException("The file is larger than 10 MB.");
        }
        if (documentTypeName == null || documentTypeName.isBlank()) {
            throw new IllegalArgumentException("Document type is required.");
        }

        String originalName = StringUtils.cleanPath(file.getOriginalFilename() == null ? "document" : file.getOriginalFilename());
        String displayName = (customFileName != null && !customFileName.isBlank())
                ? StringUtils.cleanPath(customFileName.trim())
                : originalName;
        String ext = extensionOf(originalName);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new IllegalArgumentException("Choose a PDF, DOC, DOCX, JPG or PNG file.");
        }
        if (!displayName.toLowerCase(Locale.ROOT).endsWith("." + ext)) {
            displayName = displayName + "." + ext;
        }

        User uploader = userRepository.findById(currentUser.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        String cleanType = documentTypeName.trim();
        DocumentType docType = documentTypeRepository.findByNameIgnoreCase(cleanType)
                .orElseGet(() -> documentTypeRepository.save(new DocumentType(cleanType)));

        String relativePath = "case-" + caseId + "/" + UUID.randomUUID() + "-" + sanitizeFileName(displayName);
        Path targetPath = storageRoot.resolve(relativePath).normalize();
        if (!targetPath.startsWith(storageRoot)) {
            throw new IllegalArgumentException("Invalid file path.");
        }

        try {
            Files.createDirectories(targetPath.getParent());
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not store document file.", ex);
        }

        Document saved = documentRepository.save(
                new Document(legalCase, docType, displayName, file.getSize(), relativePath, uploader)
        );
        activityHistoryService.record(
                "upload", uploader, legalCase, null, "Uploaded " + displayName);
        return DocumentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public LoadedDocument loadDocumentFile(Long documentId, AuthenticatedUser currentUser) {
        Document doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found."));
        caseService.verifyCaseAccess(doc.getLegalCase().getId(), currentUser);

        Path filePath = storageRoot.resolve(doc.getStoragePath()).normalize();
        if (!filePath.startsWith(storageRoot) || !Files.exists(filePath)) {
            throw new ResourceNotFoundException("Document file not found.");
        }
        try {
            Resource resource = new UrlResource(filePath.toUri());
            String contentType = Files.probeContentType(filePath);
            if (contentType == null) {
                contentType = guessContentType(doc.getFileName());
            }
            return new LoadedDocument(doc.getFileName(), contentType, resource);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read document file.", ex);
        }
    }

    @Transactional
    public void deleteDocument(Long documentId, AuthenticatedUser currentUser) {
        Document doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found."));
        caseService.verifyCaseAccess(doc.getLegalCase().getId(), currentUser);

        Path filePath = storageRoot.resolve(doc.getStoragePath()).normalize();
        documentRepository.delete(doc);
        if (filePath.startsWith(storageRoot)) {
            try {
                Files.deleteIfExists(filePath);
            } catch (IOException ignored) {
                // DB record is already deleted; ignore cleanup failure.
            }
        }
    }

    private static String extensionOf(String name) {
        int dot = name.lastIndexOf('.');
        return dot >= 0 && dot < name.length() - 1
                ? name.substring(dot + 1).toLowerCase(Locale.ROOT)
                : "";
    }

    private static String sanitizeFileName(String name) {
        return name.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private static String guessContentType(String fileName) {
        return switch (extensionOf(fileName)) {
            case "pdf" -> "application/pdf";
            case "png" -> "image/png";
            case "jpg", "jpeg" -> "image/jpeg";
            case "doc" -> "application/msword";
            case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            default -> "application/octet-stream";
        };
    }

    public record LoadedDocument(String fileName, String contentType, Resource resource) {}
}
