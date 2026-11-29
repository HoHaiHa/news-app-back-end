ALTER TABLE articles ADD COLUMN english_title VARCHAR(240);
ALTER TABLE articles ADD COLUMN english_slug VARCHAR(240);
ALTER TABLE articles ADD COLUMN english_excerpt VARCHAR(900);
ALTER TABLE articles ADD COLUMN english_content VARCHAR(20000);
ALTER TABLE articles ADD COLUMN english_seo_title VARCHAR(240);
ALTER TABLE articles ADD COLUMN english_seo_description VARCHAR(320);
ALTER TABLE articles ADD COLUMN english_seo_keywords VARCHAR(600);

CREATE TABLE article_countries (
  article_id BIGINT NOT NULL REFERENCES articles(id) ON DELETE CASCADE,
  country_code VARCHAR(2) NOT NULL,
  PRIMARY KEY(article_id, country_code)
);

INSERT INTO article_countries(article_id, country_code)
SELECT id, 'VN' FROM articles;

CREATE INDEX idx_article_countries_code ON article_countries(country_code, article_id);
