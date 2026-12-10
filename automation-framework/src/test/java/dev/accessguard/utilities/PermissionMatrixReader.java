package dev.accessguard.utilities;

import dev.accessguard.models.PermissionCase;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

public final class PermissionMatrixReader {
    private PermissionMatrixReader() {}

    public static List<PermissionCase> read() throws IOException {
        var resource = Objects.requireNonNull(PermissionMatrixReader.class.getResourceAsStream("/testdata/permissions.csv"));
        try (var reader = new BufferedReader(new InputStreamReader(resource, StandardCharsets.UTF_8))) {
            if (!"role,account,permission,page,allowed".equals(reader.readLine()))
                throw new IOException("Invalid permission matrix header");
            var cases = new ArrayList<PermissionCase>();
            var combinations = new HashSet<List<String>>();
            for (String line; (line = reader.readLine()) != null;) {
                String[] fields = line.split(",", -1);
                if (fields.length != 5 || (!fields[4].equals("true") && !fields[4].equals("false"))
                        || !combinations.add(List.of(fields[0], fields[2])))
                    throw new IOException("Invalid or duplicate matrix row");
                cases.add(new PermissionCase(fields[0], fields[1], fields[2], fields[3], Boolean.parseBoolean(fields[4])));
            }
            if (cases.isEmpty()) throw new IOException("Permission matrix is empty");
            return List.copyOf(cases);
        }
    }
}
