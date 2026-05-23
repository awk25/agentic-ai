package aw.base.agent.infra.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private String name = "agentic-ai";
    private String version = "0.0.1-SNAPSHOT";
    private Agent agent = new Agent();
    private Llm llm = new Llm();
    private Kafka kafka = new Kafka();

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public Agent getAgent() {
        return agent;
    }

    public void setAgent(Agent agent) {
        this.agent = agent;
    }

    public Llm getLlm() {
        return llm;
    }

    public void setLlm(Llm llm) {
        this.llm = llm;
    }

    public Kafka getKafka() {
        return kafka;
    }

    public void setKafka(Kafka kafka) {
        this.kafka = kafka;
    }

    public static class Agent {
        private int maxIterations = 10;
        private int maxStepTokens = 4000;

        public int getMaxIterations() {
            return maxIterations;
        }

        public void setMaxIterations(int maxIterations) {
            this.maxIterations = maxIterations;
        }

        public int getMaxStepTokens() {
            return maxStepTokens;
        }

        public void setMaxStepTokens(int maxStepTokens) {
            this.maxStepTokens = maxStepTokens;
        }
    }

    public static class Llm {
        private String provider = "openai";
        private String defaultModel = "gpt-4o-mini";
        private int defaultTemperature = 0;
        private int defaultMaxTokens = 2048;
        private String apiKey;
        private String groupId;

        public String getProvider() {
            return provider;
        }

        public void setProvider(String provider) {
            this.provider = provider;
        }

        public String getDefaultModel() {
            return defaultModel;
        }

        public void setDefaultModel(String defaultModel) {
            this.defaultModel = defaultModel;
        }

        public int getDefaultTemperature() {
            return defaultTemperature;
        }

        public void setDefaultTemperature(int defaultTemperature) {
            this.defaultTemperature = defaultTemperature;
        }

        public int getDefaultMaxTokens() {
            return defaultMaxTokens;
        }

        public void setDefaultMaxTokens(int defaultMaxTokens) {
            this.defaultMaxTokens = defaultMaxTokens;
        }

        public String getApiKey() {
            return apiKey;
        }

        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }

        public String getGroupId() {
            return groupId;
        }

        public void setGroupId(String groupId) {
            this.groupId = groupId;
        }
    }

    public static class Kafka {
        private String workflowTopic = "agent-workflow-events";
        private String toolTopic = "agent-tool-events";
        private boolean enabled = true;

        public String getWorkflowTopic() {
            return workflowTopic;
        }

        public void setWorkflowTopic(String workflowTopic) {
            this.workflowTopic = workflowTopic;
        }

        public String getToolTopic() {
            return toolTopic;
        }

        public void setToolTopic(String toolTopic) {
            this.toolTopic = toolTopic;
        }

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }
}