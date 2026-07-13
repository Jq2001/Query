package com.haiying.kingdee.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.haiying.kingdee.dto.FieldCapabilitySnapshot;
import com.haiying.kingdee.module.FieldDefinition;
import com.haiying.kingdee.module.ModuleDefinition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class FieldCapabilityRegistry {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(FieldCapabilityRegistry.class);

    private final ObjectMapper objectMapper;
    private final Path capabilityFile;
    private final Map<String, FieldCapabilitySnapshot> snapshots =
            new ConcurrentHashMap<String, FieldCapabilitySnapshot>();

    public FieldCapabilityRegistry(
            ObjectMapper objectMapper,
            @Value("${kingdee.field-capability-file:config/field-capabilities.json}")
            String capabilityFile
    ) {
        this.objectMapper = objectMapper;
        this.capabilityFile = Paths.get(capabilityFile).toAbsolutePath().normalize();
    }

    @PostConstruct
    public void load() {
        if (!Files.isRegularFile(capabilityFile)) {
            LOGGER.info("field_capability_file_not_found path={}", capabilityFile);
            return;
        }
        try {
            Map<String, FieldCapabilitySnapshot> loaded = objectMapper.readValue(
                    capabilityFile.toFile(),
                    new TypeReference<Map<String, FieldCapabilitySnapshot>>() {
                    }
            );
            snapshots.clear();
            if (loaded != null) {
                snapshots.putAll(loaded);
            }
            LOGGER.info(
                    "field_capability_loaded path={} moduleCount={}",
                    capabilityFile,
                    snapshots.size()
            );
        } catch (IOException exception) {
            LOGGER.warn(
                    "field_capability_load_failed path={} reason={}",
                    capabilityFile,
                    exception.getMessage()
            );
        }
    }

    public List<FieldDefinition> getQueryableFields(ModuleDefinition module) {
        FieldCapabilitySnapshot snapshot = validSnapshot(module);
        if (snapshot == null) {
            return module.getFields();
        }

        Set<String> valid = new LinkedHashSet<String>(snapshot.getValidFields());
        List<FieldDefinition> result = new ArrayList<FieldDefinition>();
        for (FieldDefinition field : module.getFields()) {
            if (valid.contains(field.getKey())) {
                result.add(field);
            }
        }
        return Collections.unmodifiableList(result);
    }

    public String getCapabilityVersion(ModuleDefinition module) {
        FieldCapabilitySnapshot snapshot = validSnapshot(module);
        if (snapshot == null) {
            return fingerprint(module) + ":unvalidated";
        }
        return snapshot.getConfigFingerprint() + ":" + snapshot.getValidatedAt();
    }

    public FieldCapabilitySnapshot getSnapshot(ModuleDefinition module) {
        FieldCapabilitySnapshot snapshot = validSnapshot(module);
        return snapshot == null ? null : copy(snapshot);
    }

    public synchronized FieldCapabilitySnapshot update(
            ModuleDefinition module,
            List<String> validFields,
            List<String> invalidFields
    ) {
        FieldCapabilitySnapshot snapshot = new FieldCapabilitySnapshot(
                module.getKey(),
                module.getFormId(),
                fingerprint(module),
                Instant.now().toString(),
                validFields,
                invalidFields
        );
        snapshots.put(module.getKey(), snapshot);
        persist();
        return copy(snapshot);
    }

    public String fingerprint(ModuleDefinition module) {
        StringBuilder source = new StringBuilder();
        source.append(module.getKey()).append('|')
                .append(module.getFormId()).append('|')
                .append(module.getIdField()).append('|')
                .append(module.getCodeField()).append('|')
                .append(module.getNameField());
        for (FieldDefinition field : module.getFields()) {
            source.append('|').append(field.getKey());
        }

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(
                    source.toString().getBytes(StandardCharsets.UTF_8)
            );
            StringBuilder result = new StringBuilder();
            for (byte value : hash) {
                result.append(String.format("%02x", value & 0xff));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("当前Java环境不支持SHA-256", exception);
        }
    }

    private FieldCapabilitySnapshot validSnapshot(ModuleDefinition module) {
        FieldCapabilitySnapshot snapshot = snapshots.get(module.getKey());
        if (snapshot == null) {
            return null;
        }
        if (!module.getFormId().equals(snapshot.getFormId())
                || !fingerprint(module).equals(snapshot.getConfigFingerprint())) {
            LOGGER.warn(
                    "field_capability_ignored module={} reason=config_changed",
                    module.getKey()
            );
            return null;
        }
        return snapshot;
    }

    private void persist() {
        try {
            Path parent = capabilityFile.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path temporary = capabilityFile.resolveSibling(
                    capabilityFile.getFileName().toString() + ".tmp"
            );
            Map<String, FieldCapabilitySnapshot> ordered =
                    new LinkedHashMap<String, FieldCapabilitySnapshot>(snapshots);
            objectMapper.writerWithDefaultPrettyPrinter()
                    .writeValue(temporary.toFile(), ordered);
            try {
                Files.move(
                        temporary,
                        capabilityFile,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE
                );
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(
                        temporary,
                        capabilityFile,
                        StandardCopyOption.REPLACE_EXISTING
                );
            }
            LOGGER.info("field_capability_saved path={}", capabilityFile);
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "无法保存字段校验结果：" + capabilityFile,
                    exception
            );
        }
    }

    private FieldCapabilitySnapshot copy(FieldCapabilitySnapshot source) {
        return new FieldCapabilitySnapshot(
                source.getModuleKey(),
                source.getFormId(),
                source.getConfigFingerprint(),
                source.getValidatedAt(),
                source.getValidFields(),
                source.getInvalidFields()
        );
    }
}
