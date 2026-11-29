ALTER TABLE categories ADD COLUMN english_name VARCHAR(120);
ALTER TABLE categories ADD COLUMN english_slug VARCHAR(160);
ALTER TABLE categories ADD COLUMN english_description VARCHAR(700);
ALTER TABLE topics ADD COLUMN english_title VARCHAR(180);
ALTER TABLE topics ADD COLUMN english_slug VARCHAR(180);
ALTER TABLE topics ADD COLUMN english_description VARCHAR(900);

CREATE TABLE category_countries (
  category_id BIGINT NOT NULL REFERENCES categories(id) ON DELETE CASCADE,
  country_code VARCHAR(2) NOT NULL,
  PRIMARY KEY(category_id, country_code)
);
CREATE TABLE topic_countries (
  topic_id BIGINT NOT NULL REFERENCES topics(id) ON DELETE CASCADE,
  country_code VARCHAR(2) NOT NULL,
  PRIMARY KEY(topic_id, country_code)
);
INSERT INTO category_countries(category_id, country_code) SELECT id, 'VN' FROM categories;
INSERT INTO category_countries(category_id, country_code) SELECT id, 'US' FROM categories;
INSERT INTO topic_countries(topic_id, country_code) SELECT id, 'VN' FROM topics;
INSERT INTO topic_countries(topic_id, country_code) SELECT id, 'US' FROM topics;

UPDATE categories SET english_name = CASE slug
  WHEN 'thoi-su' THEN 'News' WHEN 'the-gioi' THEN 'World' WHEN 'kinh-doanh' THEN 'Business'
  WHEN 'khoa-hoc-cong-nghe' THEN 'Technology' WHEN 'goc-nhin' THEN 'Opinion'
  WHEN 'bat-dong-san' THEN 'Real Estate' WHEN 'suc-khoe' THEN 'Health' WHEN 'giai-tri' THEN 'Entertainment'
  WHEN 'the-thao' THEN 'Sports' WHEN 'phap-luat' THEN 'Law' WHEN 'giao-duc' THEN 'Education'
  WHEN 'doi-song' THEN 'Life' WHEN 'oto-xe-may' THEN 'Cars' WHEN 'du-lich' THEN 'Travel'
  WHEN 'y-kien' THEN 'Commentary' WHEN 'tam-su' THEN 'Family' WHEN 'thu-gian' THEN 'Lifestyle'
  ELSE name END,
english_slug = CASE slug
  WHEN 'thoi-su' THEN 'news' WHEN 'the-gioi' THEN 'world' WHEN 'kinh-doanh' THEN 'business'
  WHEN 'khoa-hoc-cong-nghe' THEN 'technology' WHEN 'goc-nhin' THEN 'opinion'
  WHEN 'bat-dong-san' THEN 'real-estate' WHEN 'suc-khoe' THEN 'health' WHEN 'giai-tri' THEN 'entertainment'
  WHEN 'the-thao' THEN 'sports' WHEN 'phap-luat' THEN 'law' WHEN 'giao-duc' THEN 'education'
  WHEN 'doi-song' THEN 'life' WHEN 'oto-xe-may' THEN 'cars' WHEN 'du-lich' THEN 'travel'
  WHEN 'y-kien' THEN 'commentary' WHEN 'tam-su' THEN 'family' WHEN 'thu-gian' THEN 'lifestyle'
  ELSE slug END;

UPDATE categories SET english_description = CASE slug
  WHEN 'thoi-su' THEN 'National news, public policy and everyday events.'
  WHEN 'the-gioi' THEN 'International news and developments around the world.'
  WHEN 'kinh-doanh' THEN 'Business, markets, finance and the economy.'
  WHEN 'khoa-hoc-cong-nghe' THEN 'Science, technology and digital innovation.'
  WHEN 'goc-nhin' THEN 'Analysis and perspectives from contributors.'
  WHEN 'bat-dong-san' THEN 'Property markets, housing and urban development.'
  WHEN 'suc-khoe' THEN 'Health, medicine and wellbeing.'
  WHEN 'giai-tri' THEN 'Arts, entertainment, culture and celebrities.'
  WHEN 'the-thao' THEN 'Sports news, competitions and athletes.'
  WHEN 'phap-luat' THEN 'Law, legal affairs and public safety.'
  WHEN 'giao-duc' THEN 'Education, schools and learning.'
  WHEN 'doi-song' THEN 'Lifestyle, family and daily life.'
  WHEN 'oto-xe-may' THEN 'Cars, motorcycles and the mobility industry.'
  WHEN 'du-lich' THEN 'Travel destinations, journeys and experiences.'
  WHEN 'y-kien' THEN 'Reader opinions and community discussion.'
  WHEN 'tam-su' THEN 'Personal stories, relationships and family.'
  WHEN 'thu-gian' THEN 'Puzzles, humor and light reading.'
  ELSE description END;

UPDATE topics SET english_title = CASE slug
  WHEN 'do-thi' THEN 'Urban Life' WHEN 'kinh-te' THEN 'Economy'
  WHEN 'cong-nghe' THEN 'Technology' WHEN 'du-lich-xanh' THEN 'Sustainable Travel'
  ELSE title END,
english_slug = CASE slug
  WHEN 'do-thi' THEN 'urban-life' WHEN 'kinh-te' THEN 'economy'
  WHEN 'cong-nghe' THEN 'technology' WHEN 'du-lich-xanh' THEN 'sustainable-travel'
  ELSE slug END,
english_description = CASE slug
  WHEN 'do-thi' THEN 'Urban life, planning and changes in the city.'
  WHEN 'kinh-te' THEN 'Markets, businesses and economic trends.'
  WHEN 'cong-nghe' THEN 'New technology and its applications in everyday life and business.'
  WHEN 'du-lich-xanh' THEN 'Ideas for nature-friendly journeys and local experiences.'
  ELSE description END;

CREATE UNIQUE INDEX idx_categories_english_slug ON categories(english_slug);
CREATE UNIQUE INDEX idx_topics_english_slug ON topics(english_slug);
CREATE INDEX idx_category_countries_code ON category_countries(country_code, category_id);
CREATE INDEX idx_topic_countries_code ON topic_countries(country_code, topic_id);
