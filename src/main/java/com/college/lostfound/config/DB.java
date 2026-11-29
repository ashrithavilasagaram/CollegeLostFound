
package com.college.lostfound.config;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.Properties;

public class DB {

    private static final Properties props = new Properties();

    static {
        try (InputStream in = DB.class.getClassLoader()
                .getResourceAsStream("db.properties")) {

            if (in == null) {
                throw new IllegalStateException("db.properties not found");
            }

            props.load(in);

            Class.forName("com.mysql.cj.jdbc.Driver");

        } catch (Exception e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    public static Connection getConnection() throws Exception {

        String url = props.getProperty("db.url");
        String username = props.getProperty("db.username");
        String password = props.getProperty("db.password");

        Connection con = DriverManager.getConnection(url, username, password);

        System.out.println("========== DATABASE CONNECTION ==========");
        System.out.println("Connected Database: " + con.getCatalog());
        System.out.println("Connected URL: " + con.getMetaData().getURL());
        System.out.println("=========================================");

        return con;
    }
}
