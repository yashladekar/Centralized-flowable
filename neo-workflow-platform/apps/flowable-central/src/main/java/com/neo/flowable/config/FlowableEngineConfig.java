package com.neo.flowable.config;

import org.flowable.engine.ProcessEngineConfiguration;
import org.flowable.engine.RepositoryService;
import org.flowable.spring.SpringProcessEngineConfiguration;
import org.flowable.spring.boot.EngineConfigurationConfigurer;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FlowableEngineConfig {

    @Bean
    EngineConfigurationConfigurer<SpringProcessEngineConfiguration> processEngineConfigurer() {
        return config -> {
            config.setDatabaseSchemaUpdate(ProcessEngineConfiguration.DB_SCHEMA_UPDATE_TRUE);
            config.setAsyncExecutorActivate(true);
        };
    }

    @Bean
    ApplicationRunner deployCrossAppProcess(RepositoryService repositoryService) {
        return args -> {
            long existing = repositoryService.createProcessDefinitionQuery()
                    .processDefinitionKey("crossAppProcurementFlow")
                    .processDefinitionTenantId("claims-app")
                    .count();
            if (existing == 0) {
                repositoryService.createDeployment()
                        .name("crossAppProcurementFlow-claims-app")
                        .tenantId("claims-app")
                        .addClasspathResource("processes/crossAppProcurementFlow.bpmn20.xml")
                        .deploy();
            }
        };
    }
}
