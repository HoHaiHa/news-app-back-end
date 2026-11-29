CREATE TABLE categories (
  id BIGSERIAL PRIMARY KEY,
  name VARCHAR(120) NOT NULL,
  slug VARCHAR(160) NOT NULL UNIQUE,
  description VARCHAR(700),
  sort_order INTEGER NOT NULL DEFAULT 0,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL,
  updated_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_category_sort ON categories(sort_order);

CREATE TABLE topics (
  id BIGSERIAL PRIMARY KEY,
  title VARCHAR(180) NOT NULL,
  slug VARCHAR(180) NOT NULL UNIQUE,
  description VARCHAR(900),
  image_url VARCHAR(1200),
  active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL,
  updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE articles (
  id BIGSERIAL PRIMARY KEY,
  title VARCHAR(240) NOT NULL,
  slug VARCHAR(240) NOT NULL UNIQUE,
  excerpt VARCHAR(900) NOT NULL,
  content VARCHAR(20000) NOT NULL,
  cover_image VARCHAR(1200),
  image_alt VARCHAR(300),
  author VARCHAR(140) NOT NULL,
  category_id BIGINT NOT NULL REFERENCES categories(id),
  status VARCHAR(20) NOT NULL,
  published_at TIMESTAMPTZ,
  seo_title VARCHAR(240),
  seo_description VARCHAR(320),
  seo_keywords VARCHAR(600),
  view_count BIGINT NOT NULL DEFAULT 0,
  featured BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMPTZ NOT NULL,
  updated_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_articles_status_published ON articles(status,published_at);
CREATE INDEX idx_articles_category ON articles(category_id);

CREATE TABLE article_topics (
  topic_id BIGINT NOT NULL REFERENCES topics(id) ON DELETE CASCADE,
  article_id BIGINT NOT NULL REFERENCES articles(id) ON DELETE CASCADE,
  PRIMARY KEY(topic_id, article_id)
);

CREATE TABLE media_items (
  id BIGSERIAL PRIMARY KEY,
  media_type VARCHAR(20) NOT NULL,
  title VARCHAR(240) NOT NULL,
  slug VARCHAR(240) NOT NULL,
  image_url VARCHAR(1200),
  image_alt VARCHAR(300),
  description VARCHAR(2000),
  media_url VARCHAR(1500),
  duration VARCHAR(20),
  category_id BIGINT REFERENCES categories(id),
  status VARCHAR(20) NOT NULL,
  published_at TIMESTAMPTZ,
  seo_title VARCHAR(240),
  seo_description VARCHAR(320),
  created_at TIMESTAMPTZ NOT NULL,
  updated_at TIMESTAMPTZ NOT NULL,
  CONSTRAINT uk_media_type_slug UNIQUE (media_type, slug)
);
CREATE INDEX idx_media_type_status ON media_items(media_type,status);

CREATE TABLE admin_users (
  id BIGSERIAL PRIMARY KEY,
  email VARCHAR(240) NOT NULL UNIQUE,
  password_hash VARCHAR(100) NOT NULL,
  full_name VARCHAR(160) NOT NULL,
  role VARCHAR(20) NOT NULL,
  enabled BOOLEAN NOT NULL DEFAULT TRUE,
  failed_login_attempts INTEGER NOT NULL DEFAULT 0,
  locked_until TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL,
  updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE refresh_tokens (
  id BIGSERIAL PRIMARY KEY,
  user_id BIGINT NOT NULL REFERENCES admin_users(id) ON DELETE CASCADE,
  token_hash VARCHAR(64) NOT NULL UNIQUE,
  expires_at TIMESTAMPTZ NOT NULL,
  revoked_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_refresh_user ON refresh_tokens(user_id);

CREATE TABLE site_settings (
  setting_key VARCHAR(160) PRIMARY KEY,
  setting_value VARCHAR(4000),
  updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE audit_logs (
  id BIGSERIAL PRIMARY KEY,
  actor_email VARCHAR(240) NOT NULL,
  action VARCHAR(80) NOT NULL,
  resource_type VARCHAR(80) NOT NULL,
  resource_id VARCHAR(120),
  details VARCHAR(1500),
  ip_address VARCHAR(64),
  created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_audit_created ON audit_logs(created_at);
