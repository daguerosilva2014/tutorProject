CREATE TABLE audit_entries (
    id UUID PRIMARY KEY,
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,
    actor_user_id UUID REFERENCES users(id),
    actor_name VARCHAR(120) NOT NULL,
    student_id UUID REFERENCES students(id),
    entity_type VARCHAR(40) NOT NULL,
    entity_id UUID NOT NULL,
    operation VARCHAR(40) NOT NULL,
    before_state TEXT,
    after_state TEXT
);

CREATE INDEX idx_audit_entries_date ON audit_entries (occurred_at DESC, id DESC);
CREATE INDEX idx_audit_entries_entity ON audit_entries (entity_type, entity_id);
CREATE INDEX idx_audit_entries_actor ON audit_entries (actor_user_id);
CREATE INDEX idx_audit_entries_student ON audit_entries (student_id);
