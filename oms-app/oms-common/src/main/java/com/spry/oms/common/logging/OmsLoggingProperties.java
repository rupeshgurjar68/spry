package com.spry.oms.common.logging;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "oms.logging")
public class OmsLoggingProperties {

    private final Correlation correlation = new Correlation();

    public Correlation getCorrelation() {
        return correlation;
    }

    public static class Correlation {

        /**
         * When false, the servlet filter and Feign interceptor do not run (e.g. tests).
         */
        private boolean enabled = true;

        private String header = CorrelationIdConstants.HEADER;

        private String mdcKey = CorrelationIdConstants.MDC_CORRELATION_KEY;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getHeader() {
            return header;
        }

        public void setHeader(String header) {
            this.header = header;
        }

        public String getMdcKey() {
            return mdcKey;
        }

        public void setMdcKey(String mdcKey) {
            this.mdcKey = mdcKey;
        }
    }
}
