package com.newsapp.backend.config;

import com.newsapp.backend.domain.*;
import com.newsapp.backend.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Component
public class DatabaseBootstrap implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DatabaseBootstrap.class);
    private final CategoryRepository categories;
    private final ArticleRepository articles;
    private final TopicRepository topics;
    private final MediaItemRepository media;
    private final AdminUserRepository users;
    private final SiteSettingRepository settings;
    private final PasswordEncoder passwordEncoder;
    private final boolean bootstrapAdmin;
    private final String bootstrapEmail;
    private final String configuredPassword;

    public DatabaseBootstrap(CategoryRepository categories, ArticleRepository articles, TopicRepository topics,
                             MediaItemRepository media, AdminUserRepository users, SiteSettingRepository settings,
                             PasswordEncoder passwordEncoder,
                             @Value("${app.bootstrap.enabled:true}") boolean bootstrapAdmin,
                             @Value("${app.bootstrap.email:admin@newsapp.local}") String bootstrapEmail,
                             @Value("${app.bootstrap.password:}") String configuredPassword) {
        this.categories = categories;
        this.articles = articles;
        this.topics = topics;
        this.media = media;
        this.users = users;
        this.settings = settings;
        this.passwordEncoder = passwordEncoder;
        this.bootstrapAdmin = bootstrapAdmin;
        this.bootstrapEmail = bootstrapEmail;
        this.configuredPassword = configuredPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedCategories();
        seedArticles();
        seedTopics();
        seedMedia();
        seedSettings();
        seedAdmin();
    }

    private void seedCategories() {
        if (categories.count() > 0) return;
        List<String[]> rows = List.of(
                new String[]{"Thời sự", "thoi-su"}, new String[]{"Thế giới", "the-gioi"},
                new String[]{"Kinh doanh", "kinh-doanh"}, new String[]{"Khoa học công nghệ", "khoa-hoc-cong-nghe"},
                new String[]{"Góc nhìn", "goc-nhin"}, new String[]{"Bất động sản", "bat-dong-san"},
                new String[]{"Sức khỏe", "suc-khoe"}, new String[]{"Giải trí", "giai-tri"},
                new String[]{"Thể thao", "the-thao"}, new String[]{"Pháp luật", "phap-luat"},
                new String[]{"Giáo dục", "giao-duc"}, new String[]{"Đời sống", "doi-song"},
                new String[]{"Xe", "oto-xe-may"}, new String[]{"Du lịch", "du-lich"},
                new String[]{"Ý kiến", "y-kien"}, new String[]{"Tâm sự", "tam-su"},
                new String[]{"Thư giãn", "thu-gian"}
        );
        List<Category> values = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            Category category = new Category();
            category.setName(rows.get(i)[0]);
            category.setSlug(rows.get(i)[1]);
            category.setEnglishName(englishCategoryName(rows.get(i)[1]));
            category.setEnglishSlug(englishCategorySlug(rows.get(i)[1]));
            category.setEnglishDescription(englishCategoryDescription(rows.get(i)[1]));
            category.setSortOrder(i + 1);
            category.setActive(true);
            category.getCountryCodes().addAll(List.of("VN", "US"));
            values.add(category);
        }
        categories.saveAll(values);
    }

    private void seedArticles() {
        if (articles.count() > 0) return;
        List<StorySeed> stories = List.of(
                new StorySeed("thanh-pho-mo-rong-khong-gian-song", "Thành phố mở rộng không gian sống bên những dòng sông", "thoi-su", "Những dự án chỉnh trang ven sông đang tạo thêm không gian công cộng và kết nối các khu dân cư lâu đời với đô thị hiện đại.", "https://images.unsplash.com/photo-1519608487953-e999c86e7455?auto=format&fit=crop&w=1500&q=90", "Thành phố nhìn từ trên cao lúc hoàng hôn", "Phương Anh"),
                new StorySeed("thi-truong-ban-le-mua-mua-sam-cuoi-nam", "Thị trường bán lẻ bước vào mùa mua sắm cuối năm", "kinh-doanh", "Các thương hiệu điều chỉnh trải nghiệm tại cửa hàng và trên nền tảng số để đón nhu cầu tăng cao.", "https://images.unsplash.com/photo-1441986300917-64674bd600d8?auto=format&fit=crop&w=900&q=85", "Không gian cửa hàng thời trang sáng đèn", "Thanh Hà"),
                new StorySeed("mot-ngay-song-cham-giua-long-do-thi", "Một ngày sống chậm giữa lòng đô thị", "doi-song", "Những khoảng xanh nhỏ đang trở thành điểm hẹn quen thuộc của người dân sau giờ làm.", "https://images.unsplash.com/photo-1441974231531-c6227db76b6e?auto=format&fit=crop&w=900&q=85", "Ánh nắng xuyên qua tán cây xanh", "Ngọc Lan"),
                new StorySeed("the-he-van-dong-vien-tre-va-giac-mo-vuon-xa", "Thế hệ vận động viên trẻ và giấc mơ vươn xa", "the-thao", "Đầu tư bài bản cùng niềm đam mê đang mở thêm cơ hội cho nhiều tài năng mới.", "https://images.unsplash.com/photo-1461896836934-ffe607ba8211?auto=format&fit=crop&w=900&q=85", "Vận động viên chạy trên đường đua", "Minh Đức"),
                new StorySeed("cac-thanh-pho-chuan-bi-cho-mua-dong", "Các thành phố chuẩn bị cho mùa đông nhiều biến động", "the-gioi", "Chính quyền địa phương tăng cường phương án ứng phó thời tiết cực đoan và bảo đảm năng lượng.", "https://images.unsplash.com/photo-1483664852095-d6cc6870702d?auto=format&fit=crop&w=900&q=85", "Ngôi nhà giữa khung cảnh mùa đông", "Hải Yến"),
                new StorySeed("ai-ho-tro-doanh-nghiep-nho", "Doanh nghiệp nhỏ bắt đầu ứng dụng AI vào công việc hàng ngày", "khoa-hoc-cong-nghe", "Các công cụ tự động hóa giúp tiết kiệm thời gian xử lý văn bản, chăm sóc khách hàng và phân tích dữ liệu.", "https://images.unsplash.com/photo-1518770660439-4636190af475?auto=format&fit=crop&w=900&q=85", "Bảng mạch điện tử với các linh kiện công nghệ", "Tuấn Minh"),
                new StorySeed("cong-vien-nho-giu-nhip-song-do-thi", "Công viên nhỏ có thể giữ nhịp sống đô thị cân bằng hơn", "goc-nhin", "Một khoảng xanh gần nhà giúp cư dân có thêm nơi nghỉ ngơi, vận động và gặp gỡ nhau.", "https://images.unsplash.com/photo-1519331379826-f10be5486c6f?auto=format&fit=crop&w=900&q=85", "Lối đi bộ xanh trong công viên", "Lê Hoàng"),
                new StorySeed("thoi-quen-di-bo-moi-ngay", "Duy trì thói quen đi bộ mỗi ngày từ những mục tiêu nhỏ", "suc-khoe", "Các chuyên gia khuyên người mới bắt đầu chọn quãng đường phù hợp và tăng dần thời lượng vận động.", "https://images.unsplash.com/photo-1476480862126-209bfaa8edc8?auto=format&fit=crop&w=900&q=85", "Người đi bộ trên con đường trong công viên", "Mai Phương"),
                new StorySeed("dem-nhac-tre-thu-hut-khan-gia", "Đêm nhạc trẻ thu hút khán giả bằng sân khấu gần gũi", "giai-tri", "Nhiều chương trình chọn không gian vừa phải để nghệ sĩ giao lưu trực tiếp với người nghe.", "https://images.unsplash.com/photo-1501386761578-eac5c94b800a?auto=format&fit=crop&w=900&q=85", "Khán giả tham dự một buổi biểu diễn âm nhạc", "Khánh Ly"),
                new StorySeed("nhung-cung-duong-dep-cho-chuyen-di-cuoi-tuan", "Những cung đường đẹp cho chuyến đi cuối tuần", "du-lich", "Các tuyến ngoại ô kết hợp cảnh quan thiên nhiên với điểm dừng chân và trải nghiệm địa phương.", "https://images.unsplash.com/photo-1500530855697-b586d89ba3ee?auto=format&fit=crop&w=900&q=85", "Con đường uốn quanh sườn núi giữa thiên nhiên", "Gia Bảo"),
                new StorySeed("thuong-hieu-ban-le-tang-toc-chuyen-doi-so", "Thương hiệu bán lẻ tăng tốc chuyển đổi số trong mùa cao điểm", "kinh-doanh", "Doanh nghiệp đầu tư dữ liệu và dịch vụ đa kênh để rút ngắn hành trình mua sắm của khách hàng.", "https://images.unsplash.com/photo-1556742049-0cfed4f6a45d?auto=format&fit=crop&w=900&q=85", "Khách hàng thanh toán tại quầy", "Thanh Hà"),
                new StorySeed("nguoi-tieu-dung-uu-tien-trai-nghiem-mua-sam", "Người tiêu dùng ưu tiên trải nghiệm mua sắm thuận tiện", "kinh-doanh", "Giao hàng linh hoạt, thông tin minh bạch và chính sách đổi trả rõ ràng ảnh hưởng đến quyết định mua hàng.", "https://images.unsplash.com/photo-1472851294608-062f824d29cc?auto=format&fit=crop&w=900&q=85", "Khách hàng lựa chọn sản phẩm trong cửa hàng", "Minh Trang")
        );
        Instant now = Instant.now();
        for (int i = 0; i < stories.size(); i++) {
            StorySeed story = stories.get(i);
            Category category = categories.findBySlug(story.categorySlug()).orElseThrow();
            NewsArticle article = new NewsArticle();
            article.setTitle(story.title());
            article.setSlug(story.slug());
            article.setExcerpt(story.excerpt());
            article.setContent(story.excerpt() + "\n\n" + story.excerpt() + " Đọc thêm những phân tích và thông tin mới nhất từ tòa soạn.");
            article.setCoverImage(story.image());
            article.setImageAlt(story.alt());
            article.setAuthor(story.author());
            article.setCategory(category);
            article.getCountryCodes().add("VN");
            article.setStatus(ContentStatus.PUBLISHED);
            article.setPublishedAt(now.minus((stories.size() - i) * 11L, ChronoUnit.MINUTES));
            article.setSeoTitle(story.title() + " - Newsora");
            article.setSeoDescription(story.excerpt());
            article.setSeoKeywords(category.getName() + ", tin tức");
            article.setViewCount(2500L - i * 137L);
            article.setFeatured(i == 0 || i == 1 || i == 5);
            articles.save(article);
        }
    }

    private void seedTopics() {
        if (topics.count() > 0) return;
        createTopic("Đô thị", "do-thi", "Nhịp sống, quy hoạch và những thay đổi trong không gian đô thị.",
                List.of("thanh-pho-mo-rong-khong-gian-song", "mot-ngay-song-cham-giua-long-do-thi", "cong-vien-nho-giu-nhip-song-do-thi"));
        createTopic("Kinh tế", "kinh-te", "Thị trường, doanh nghiệp và xu hướng kinh tế.",
                List.of("thi-truong-ban-le-mua-mua-sam-cuoi-nam", "thuong-hieu-ban-le-tang-toc-chuyen-doi-so", "nguoi-tieu-dung-uu-tien-trai-nghiem-mua-sam"));
        createTopic("Công nghệ", "cong-nghe", "Công nghệ mới và ứng dụng trong đời sống, kinh doanh.",
                List.of("ai-ho-tro-doanh-nghiep-nho"));
        createTopic("Du lịch xanh", "du-lich-xanh", "Gợi ý hành trình gần gũi với thiên nhiên và cộng đồng địa phương.",
                List.of("nhung-cung-duong-dep-cho-chuyen-di-cuoi-tuan"));
    }

    private void createTopic(String title, String slug, String description, List<String> articleSlugs) {
        Topic topic = new Topic();
        topic.setTitle(title);
        topic.setSlug(slug);
        topic.setDescription(description);
        topic.setEnglishTitle(switch (slug) {
            case "do-thi" -> "Urban Life"; case "kinh-te" -> "Economy";
            case "cong-nghe" -> "Technology"; case "du-lich-xanh" -> "Sustainable Travel";
            default -> title;
        });
        topic.setEnglishSlug(switch (slug) {
            case "do-thi" -> "urban-life"; case "kinh-te" -> "economy";
            case "cong-nghe" -> "technology"; case "du-lich-xanh" -> "sustainable-travel";
            default -> slug;
        });
        topic.setEnglishDescription(switch (slug) {
            case "do-thi" -> "Urban life, planning and changes in the city.";
            case "kinh-te" -> "Markets, businesses and economic trends.";
            case "cong-nghe" -> "New technology and its applications in everyday life and business.";
            case "du-lich-xanh" -> "Ideas for nature-friendly journeys and local experiences.";
            default -> description;
        });
        topic.setActive(true);
        topic.getCountryCodes().addAll(List.of("VN", "US"));
        for (String articleSlug : articleSlugs) articles.findBySlug(articleSlug).ifPresent(topic.getArticles()::add);
        topics.save(topic);
    }

    private void seedMedia() {
        if (media.count() > 0) return;
        List<NewsArticle> stories = articles.findAll().stream().sorted(Comparator.comparing(NewsArticle::getPublishedAt)).toList();
        for (NewsArticle story : stories) {
            MediaItem photo = mediaFrom(story, MediaType.PHOTO, "Bộ ảnh: " + story.getTitle(), null, "Bộ ảnh");
            media.save(photo);
        }
        for (int i = 0; i < Math.min(6, stories.size()); i++) {
            NewsArticle story = stories.get(i);
            media.save(mediaFrom(story, MediaType.VIDEO, story.getTitle(),
                    "https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4",
                    new String[]{"02:14", "01:48", "03:05", "04:21", "02:32", "01:56"}[i]));
            media.save(mediaFrom(story, MediaType.PODCAST, "Điểm tin: " + story.getTitle(), null,
                    new String[]{"08:42", "12:16", "09:35", "11:08", "07:54", "10:21"}[i]));
        }
    }

    private MediaItem mediaFrom(NewsArticle story, MediaType type, String title, String mediaUrl, String duration) {
        MediaItem item = new MediaItem();
        item.setType(type);
        item.setTitle(title);
        item.setSlug(story.getSlug());
        item.setImageUrl(story.getCoverImage());
        item.setImageAlt(story.getImageAlt());
        item.setDescription(story.getExcerpt());
        item.setMediaUrl(mediaUrl);
        item.setDuration(duration);
        item.setCategory(story.getCategory());
        item.setStatus(ContentStatus.PUBLISHED);
        item.setPublishedAt(story.getPublishedAt());
        item.setSeoTitle(title + " - Newsora");
        item.setSeoDescription(story.getExcerpt());
        return item;
    }

    private String englishCategoryName(String slug) {
        return switch (slug) {
            case "thoi-su" -> "News"; case "the-gioi" -> "World"; case "kinh-doanh" -> "Business";
            case "khoa-hoc-cong-nghe" -> "Technology"; case "goc-nhin" -> "Opinion";
            case "bat-dong-san" -> "Real Estate"; case "suc-khoe" -> "Health"; case "giai-tri" -> "Entertainment";
            case "the-thao" -> "Sports"; case "phap-luat" -> "Law"; case "giao-duc" -> "Education";
            case "doi-song" -> "Life"; case "oto-xe-may" -> "Cars"; case "du-lich" -> "Travel";
            case "y-kien" -> "Commentary"; case "tam-su" -> "Family"; case "thu-gian" -> "Lifestyle";
            default -> slug;
        };
    }

    private String englishCategorySlug(String slug) {
        return switch (slug) {
            case "thoi-su" -> "news"; case "the-gioi" -> "world"; case "kinh-doanh" -> "business";
            case "khoa-hoc-cong-nghe" -> "technology"; case "goc-nhin" -> "opinion";
            case "bat-dong-san" -> "real-estate"; case "suc-khoe" -> "health"; case "giai-tri" -> "entertainment";
            case "the-thao" -> "sports"; case "phap-luat" -> "law"; case "giao-duc" -> "education";
            case "doi-song" -> "life"; case "oto-xe-may" -> "cars"; case "du-lich" -> "travel";
            case "y-kien" -> "commentary"; case "tam-su" -> "family"; case "thu-gian" -> "lifestyle";
            default -> slug;
        };
    }

    private String englishCategoryDescription(String slug) {
        return switch (slug) {
            case "thoi-su" -> "National news, public policy and everyday events.";
            case "the-gioi" -> "International news and developments around the world.";
            case "kinh-doanh" -> "Business, markets, finance and the economy.";
            case "khoa-hoc-cong-nghe" -> "Science, technology and digital innovation.";
            case "goc-nhin" -> "Analysis and perspectives from contributors.";
            case "bat-dong-san" -> "Property markets, housing and urban development.";
            case "suc-khoe" -> "Health, medicine and wellbeing.";
            case "giai-tri" -> "Arts, entertainment, culture and celebrities.";
            case "the-thao" -> "Sports news, competitions and athletes.";
            case "phap-luat" -> "Law, legal affairs and public safety.";
            case "giao-duc" -> "Education, schools and learning.";
            case "doi-song" -> "Lifestyle, family and daily life.";
            case "oto-xe-may" -> "Cars, motorcycles and the mobility industry.";
            case "du-lich" -> "Travel destinations, journeys and experiences.";
            case "y-kien" -> "Reader opinions and community discussion.";
            case "tam-su" -> "Personal stories, relationships and family.";
            case "thu-gian" -> "Puzzles, humor and light reading.";
            default -> "News and updates.";
        };
    }

    private void seedSettings() {
        migrateDefaultSetting("site.name", "VnExpress", "Newsora");
        if (!settings.existsById("site.description")) setting("site.description", "Tin nhanh Việt Nam và thế giới, cập nhật liên tục.");
        migrateDefaultSetting("seo.defaultTitle", "VnExpress - Báo tiếng Việt nhiều người xem nhất", "Newsora - Tin tức Việt Nam và thế giới");
        if (!settings.existsById("seo.defaultDescription")) setting("seo.defaultDescription", "Tin nhanh Việt Nam và thế giới, cập nhật liên tục.");
        if (!settings.existsById("seo.ogImage")) setting("seo.ogImage", "");
    }

    private void migrateDefaultSetting(String key, String legacyValue, String newValue) {
        var current = settings.findById(key);
        if (current.isEmpty()) {
            setting(key, newValue);
        } else if (legacyValue.equals(current.get().getValue())) {
            current.get().setValue(newValue);
            settings.save(current.get());
        }
    }

    private void setting(String key, String value) {
        SiteSetting setting = new SiteSetting();
        setting.setKey(key);
        setting.setValue(value);
        settings.save(setting);
    }

    private void seedAdmin() {
        if (!bootstrapAdmin || users.count() > 0) return;
        String password = configuredPassword;
        boolean generated = password == null || password.isBlank();
        if (generated) {
            byte[] bytes = new byte[24];
            new SecureRandom().nextBytes(bytes);
            password = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        }
        if (password.length() < 12) throw new IllegalStateException("ADMIN_PASSWORD must have at least 12 characters.");
        AdminUser admin = new AdminUser();
        admin.setEmail(bootstrapEmail.trim().toLowerCase(Locale.ROOT));
        admin.setFullName("Administrator");
        admin.setRole(AdminRole.ADMIN);
        admin.setEnabled(true);
        admin.setPasswordHash(passwordEncoder.encode(password));
        users.save(admin);
        if (generated) {
            log.warn("Initial CMS admin created. Email: {} | One-time password: {} | Change it after signing in.", bootstrapEmail, password);
        } else {
            log.info("Initial CMS admin created for {} from ADMIN_PASSWORD.", bootstrapEmail);
        }
    }

    private record StorySeed(String slug, String title, String categorySlug, String excerpt, String image, String alt, String author) { }
}
