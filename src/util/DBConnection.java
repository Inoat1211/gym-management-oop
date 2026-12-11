package util;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Lớp kết nối cơ sở dữ liệu theo mẫu Singleton: cả chương trình dùng chung
 * đúng một đối tượng và một kết nối tới MySQL.
 *
 * Mật khẩu không nằm trong mã nguồn mà đọc từ tệp config.properties ở thư mục
 * gốc dự án. Tệp đó nằm trong .gitignore nên không bị đẩy lên GitHub; mỗi
 * thành viên tự tạo bản của mình từ config.properties.example.
 *
 * Cách dùng ở các lớp DAO:
 *     Connection conn = DBConnection.getInstance().getConnection();
 * Không đóng kết nối này trong DAO, vì cả chương trình dùng chung.
 */
public class DBConnection {

    private static final String CONFIG_FILE = "config.properties";

    /** Đối tượng duy nhất của lớp (mẫu Singleton). */
    private static DBConnection instance;

    private final String url;
    private final String user;
    private final String password;

    private Connection connection;

    /** Hàm dựng để private nên bên ngoài không thể tạo thêm đối tượng thứ hai. */
    private DBConnection() {
        Properties props = loadConfig();
        this.url = props.getProperty("db.url");
        this.user = props.getProperty("db.user");
        this.password = props.getProperty("db.password");

        if (url == null || user == null || password == null) {
            throw new RuntimeException("Tệp " + CONFIG_FILE
                    + " thiếu một trong ba dòng db.url, db.user, db.password.");
        }

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("Không nạp được driver MySQL. "
                    + "Kiểm tra tệp mysql-connector-j-26.10.0.jar trong thư mục lib/.", e);
        }
    }

    /** Lấy đối tượng duy nhất, lần gọi đầu tiên sẽ tạo nó. */
    public static synchronized DBConnection getInstance() {
        if (instance == null) {
            instance = new DBConnection();
        }
        return instance;
    }

    /** Lấy kết nối dùng chung, tự mở lại nếu kết nối cũ đã bị đóng. */
    public Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            connection = DriverManager.getConnection(url, user, password);
        }
        return connection;
    }

    /** Đóng kết nối, chỉ gọi khi thoát chương trình. */
    public void closeConnection() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException e) {
                System.err.println("Lỗi khi đóng kết nối: " + e.getMessage());
            } finally {
                connection = null;
            }
        }
    }

    /**
     * Đọc config.properties: tìm ở thư mục gốc dự án trước, không thấy thì tìm
     * trong classpath (trường hợp sau này đóng gói thành tệp .jar).
     */
    private Properties loadConfig() {
        Properties props = new Properties();

        Path file = Paths.get(CONFIG_FILE);
        if (Files.exists(file)) {
            try (Reader reader = new InputStreamReader(
                    new FileInputStream(file.toFile()), StandardCharsets.UTF_8)) {
                props.load(reader);
                return props;
            } catch (IOException e) {
                throw new RuntimeException("Không đọc được tệp " + CONFIG_FILE, e);
            }
        }

        try (InputStream in = DBConnection.class.getClassLoader()
                .getResourceAsStream(CONFIG_FILE)) {
            if (in != null) {
                props.load(new InputStreamReader(in, StandardCharsets.UTF_8));
                return props;
            }
        } catch (IOException e) {
            throw new RuntimeException("Không đọc được tệp " + CONFIG_FILE, e);
        }

        throw new RuntimeException("Không tìm thấy tệp " + CONFIG_FILE
                + ". Hãy chép config.properties.example thành config.properties "
                + "ở thư mục gốc dự án rồi điền mật khẩu MySQL của máy bạn.");
    }
}