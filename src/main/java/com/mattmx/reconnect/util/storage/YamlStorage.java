package com.mattmx.reconnect.util.storage;

import com.mattmx.reconnect.ReconnectVelocity;
import com.mattmx.reconnect.util.Config;
import java.time.Duration;
import java.time.temporal.TemporalUnit;
import java.util.concurrent.TimeUnit;
import org.simpleyaml.configuration.file.YamlConfiguration;

import java.io.IOException;

public class YamlStorage extends StorageMethod {

    public YamlConfiguration data;
    public String dataPath = ReconnectVelocity.get().getDataFolder() + "/data.yml";
    private Duration timeout;

    @Override
    public void init() {
        data = Config.get(dataPath);
        timeout = Duration.of(Config.DEFAULT.getInt("reconnect-timeout", 120), TimeUnit.SECONDS.toChronoUnit());
    }

    @Override
    public void setLastServer(String uuid, String servername) {
        data.set(uuid + ".server", servername);
        data.set(uuid + ".last-connect", System.currentTimeMillis());
    }

    @Override
    public String getLastServer(String uuid) {
        long lastConnect = data.getLong(uuid + ".last-connect", -1);
        long difference = System.currentTimeMillis() - lastConnect;

        if (lastConnect == -1 || difference > timeout.toMillis()) {
            return null;
        }

        return data.getString(uuid + ".server");
    }

    @Override
    public void save() {
        try {
            data.save(dataPath);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public String getMethod() {
        return "yaml";
    }
}
