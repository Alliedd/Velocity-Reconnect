package com.mattmx.reconnect.util.storage;

import com.mattmx.reconnect.ReconnectVelocity;
import com.mattmx.reconnect.util.Config;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import org.simpleyaml.configuration.file.FileConfiguration;

import java.sql.*;

public class SQLiteStorage extends StorageMethod {
    private Statement statement;
    private Duration timeout;

    @Override
    public void init() {
        timeout = Duration.of(Config.DEFAULT.getInt("reconnect-timeout", 120), TimeUnit.SECONDS.toChronoUnit());
        try {
            FileConfiguration config = Config.DEFAULT;
            Class.forName("org.sqlite.JDBC");
            Connection conn = DriverManager.getConnection(
                    "jdbc:sqlite:" + ReconnectVelocity.get().getDataFolder() + "/"
                            + config.getString("storage.data.database", "reconnect.db")
            );
            statement = conn.createStatement();
            statement.setQueryTimeout(0);
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS reconnect_data(" +
                    "uuid TEXT," +
                    "lastserver TEXT," +
                    "lastconnect INTEGER," +
                    "PRIMARY KEY(uuid))");
        } catch (SQLException | ClassNotFoundException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void setLastServer(String uuid, String servername) {
        try {
            statement.executeUpdate(
                    "INSERT OR IGNORE INTO reconnect_data VALUES ('" + uuid + "', '" + servername + "', '"+System.currentTimeMillis()+"');" +
                            "UPDATE reconnect_data SET lastserver = '" + servername + "', lastconnect = '"+System.currentTimeMillis()+"' where uuid ='" + uuid + "'"
            );
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @Override
    public String getLastServer(String uuid) {
        try {
            ResultSet rs = statement.executeQuery("SELECT lastserver, lastconnect FROM reconnect_data WHERE uuid = '" + uuid + "'");
            if (rs.next()) {
                long lastconnect = rs.getLong("lastconnect");
                long difference = System.currentTimeMillis() - lastconnect;

                if (difference > timeout.toMillis()) {
                    return null;
                }
                
                return rs.getString("lastserver");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public void save() {
        try {
            statement.closeOnCompletion();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @Override
    public String getMethod() {
        return "sqlite";
    }
}
