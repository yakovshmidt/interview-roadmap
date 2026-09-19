ALTER TABLE admin_audit_log
    ADD COLUMN roadmap_template_id UUID,
    ADD COLUMN roadmap_template_version BIGINT;

CREATE INDEX idx_admin_audit_log_roadmap_template
    ON admin_audit_log (roadmap_template_id, created_at DESC)
    WHERE roadmap_template_id IS NOT NULL;
