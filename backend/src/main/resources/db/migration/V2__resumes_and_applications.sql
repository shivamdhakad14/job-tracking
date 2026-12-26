CREATE TABLE resumes (
                         id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                         user_id UUID NOT NULL,
                         label VARCHAR(150) NOT NULL,
                         file_path VARCHAR(500) NOT NULL,
                         sha256 VARCHAR(64) NOT NULL,
                         created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                         CONSTRAINT fk_resumes_user
                             FOREIGN KEY (user_id)
                                 REFERENCES users(id)
                                 ON DELETE CASCADE,

                         CONSTRAINT uk_resumes_user_sha256
                             UNIQUE (user_id, sha256)
);

CREATE INDEX idx_resumes_created_at
    ON resumes(created_at DESC);

CREATE TABLE applications (
                              id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                              user_id UUID NOT NULL,
                              company VARCHAR(200) NOT NULL,
                              role VARCHAR(200) NOT NULL,
                              job_url VARCHAR(1000),
                              description TEXT,
                              resume_id UUID,
                              status VARCHAR(30) NOT NULL DEFAULT 'SAVED',
                              source VARCHAR(100),
                              applied_at TIMESTAMPTZ,
                              salary VARCHAR(100),
                              contact VARCHAR(200),
                              created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                              updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                              CONSTRAINT fk_applications_user
                                  FOREIGN KEY (user_id)
                                      REFERENCES users(id)
                                      ON DELETE CASCADE,

                              CONSTRAINT fk_applications_resume
                                  FOREIGN KEY (resume_id)
                                      REFERENCES resumes(id)
                                      ON DELETE SET NULL
);

CREATE INDEX idx_applications_user_id
    ON applications(user_id);

CREATE INDEX idx_applications_user_status
    ON applications(user_id, status);

CREATE INDEX idx_applications_user_applied_at
    ON applications(user_id, applied_at DESC);

CREATE INDEX idx_applications_company
    ON applications(user_id, company);

CREATE INDEX idx_applications_resume_id
    ON applications(resume_id);