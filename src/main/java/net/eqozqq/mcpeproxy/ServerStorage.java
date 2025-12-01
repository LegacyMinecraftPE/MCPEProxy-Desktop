package net.eqozqq.mcpeproxy;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class ServerStorage {
    private static final String FILE_NAME = "servers.json";
    private static final Gson gson = new Gson();

    public static List<Server> loadServers() {
        File file = new File(FILE_NAME);
        if (!file.exists()) {
            return new ArrayList<>();
        }

        try (FileReader reader = new FileReader(file)) {
            Type listType = new TypeToken<ArrayList<Server>>(){}.getType();
            List<Server> servers = gson.fromJson(reader, listType);
            return servers != null ? servers : new ArrayList<>();
        } catch (IOException e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    public static void saveServers(List<Server> servers) {
        try (FileWriter writer = new FileWriter(FILE_NAME)) {
            gson.toJson(servers, writer);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}