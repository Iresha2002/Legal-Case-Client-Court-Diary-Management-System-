CREATE TABLE reminders (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    case_id BIGINT REFERENCES cases(id) ON DELETE SET NULL,
    client_name VARCHAR(150),
    reminder_type VARCHAR(60) NOT NULL,
    title VARCHAR(200) NOT NULL,
    reminder_date DATE NOT NULL,
    reminder_time TIME NOT NULL,
    notes TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'Upcoming',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_reminders_user_id ON reminders(user_id);
CREATE INDEX idx_reminders_date_time ON reminders(reminder_date, reminder_time);
