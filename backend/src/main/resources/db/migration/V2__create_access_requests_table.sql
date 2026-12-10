CREATE TABLE access_requests (
    id BIGSERIAL PRIMARY KEY,
    case_id BIGINT NOT NULL REFERENCES cases(id) ON DELETE CASCADE,
    requester_id BIGINT NOT NULL REFERENCES users(id),
    requested_access VARCHAR(60) NOT NULL,
    reason TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'Pending',
    decided_by BIGINT REFERENCES users(id),
    decided_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_access_requests_case_id ON access_requests(case_id);
CREATE INDEX idx_access_requests_requester_id ON access_requests(requester_id);
