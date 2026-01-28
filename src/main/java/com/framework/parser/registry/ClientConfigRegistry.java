package com.framework.parser.registry;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.framework.parser.config.ClientConfig;
import com.framework.parser.exception.ClientConfigException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Registry for client configurations
 * Loads YAML configs from classpath and caches them
 */
@Slf4j
@Component
public class ClientConfigRegistry {
    
    private final Map<String, ClientConfig> configCache = new HashMap<>();
    private final ObjectMapper yamlMapper = new ObjectMapper(new YAMLFactory());
    private final PathMatchingResourcePatternResolver resourceResolver = new PathMatchingResourcePatternResolver();
    
    private static final String CONFIG_LOCATION = "classpath:client-configs/*.yml";
    
    /**
     * Load all client configurations at startup
     */
    @PostConstruct
    public void loadConfigurations() {
        log.info("Loading client configurations from: {}", CONFIG_LOCATION);
        
        try {
            Resource[] resources = resourceResolver.getResources(CONFIG_LOCATION);
            
            if (resources.length == 0) {
                log.warn("No client configuration files found at: {}", CONFIG_LOCATION);
                return;
            }
            
            for (Resource resource : resources) {
                loadConfiguration(resource);
            }
            
            log.info("Successfully loaded {} client configurations", configCache.size());
            
        } catch (IOException e) {
            log.error("Failed to load client configurations", e);
            throw new ClientConfigException("Failed to load client configurations", e);
        }
    }
    
    /**
     * Load a single configuration file
     */
    private void loadConfiguration(Resource resource) {
        try (InputStream is = resource.getInputStream()) {
            ClientConfig config = yamlMapper.readValue(is, ClientConfig.class);
            
            if (config.getClient() == null || config.getClient().getId() == null) {
                log.warn("Skipping configuration file {} - missing client ID", resource.getFilename());
                return;
            }
            
            String clientId = config.getClient().getId();
            configCache.put(clientId, config);
            
            log.info("Loaded configuration for client: {} from file: {}", 
                    clientId, resource.getFilename());
            
        } catch (IOException e) {
            log.error("Failed to load configuration from file: {}", resource.getFilename(), e);
        }
    }
    
    /**
     * Get configuration for a specific client
     */
    @Cacheable(value = "clientConfigs", key = "#clientId")
    public ClientConfig getConfig(String clientId) {
        ClientConfig config = configCache.get(clientId);
        
        if (config == null) {
            log.error("No configuration found for client: {}", clientId);
            throw new ClientConfigException("No configuration found for client: " + clientId);
        }
        
        return config;
    }
    
    /**
     * Check if a client configuration exists
     */
    public boolean hasConfig(String clientId) {
        return configCache.containsKey(clientId);
    }
    
    /**
     * Get all registered client IDs
     */
    public Map<String, ClientConfig> getAllConfigs() {
        return new HashMap<>(configCache);
    }
    
    /**
     * Reload configuration for a specific client (for hot-reload scenarios)
     */
    public void reloadConfig(String clientId) {
        log.info("Reloading configuration for client: {}", clientId);
        
        try {
            String configPath = "classpath:client-configs/" + clientId + ".yml";
            Resource resource = resourceResolver.getResource(configPath);
            
            if (resource.exists()) {
                loadConfiguration(resource);
                log.info("Successfully reloaded configuration for client: {}", clientId);
            } else {
                log.warn("Configuration file not found for client: {}", clientId);
            }
            
        } catch (Exception e) {
            log.error("Failed to reload configuration for client: {}", clientId, e);
            throw new ClientConfigException("Failed to reload configuration for client: " + clientId, e);
        }
    }
    
    /**
     * Reload all configurations (for admin operations)
     */
    public void reloadAllConfigs() {
        log.info("Reloading all client configurations");
        configCache.clear();
        loadConfigurations();
    }
}
