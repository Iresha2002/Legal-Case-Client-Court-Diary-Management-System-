package com.legal.diary_backend.controller;

import com.legal.diary_backend.dto.DocumentResponse;
import com.legal.diary_backend.security.AuthenticatedUser;
import com.legal.diary_backend.service.DocumentService;
import com.legal.diary_backend.service.DocumentService.LoadedDocument;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping("/cases/{caseId}/documents")
    public List<DocumentResponse> listForCase(
            @PathVariable Long caseId,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return documentService.listDocumentsForCase(caseId, currentUser);
    }

    @PostMapping(value = "/cases/{caseId}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentResponse upload(
            @PathVariable Long caseId,
            @RequestParam("file") MultipartFile file,
            @RequestParam("documentType") String documentType,
            @RequestParam(value = "fileName", required = false) String fileName,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return documentService.uploadDocument(caseId, file, documentType, fileName, currentUser);
    }

    @GetMapping("/documents/{id}/download")
    public ResponseEntity<Resource> download(
            @PathVariable Long id,
            @RequestParam(value = "download", defaultValue = "false") boolean attachment,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        LoadedDocument loaded = documentService.loadDocumentFile(id, currentUser);
        String disposition = (attachment ? "attachment" : "inline")
                + "; filename=\"" + loaded.fileName().replace("\"", "") + "\"";
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(loaded.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition)
                .body(loaded.resource());
    }

    @DeleteMapping("/documents/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        documentService.deleteDocument(id, currentUser);
    }
}
