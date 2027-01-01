package com.epam.training.support;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import ch.qos.logback.core.read.ListAppender;
import org.slf4j.LoggerFactory;
import java.util.List;
/** Capture MDC eagerly before the request filter clears the thread context. */
public final class LogCapture implements AutoCloseable {
    private final Logger logger;
    private final ListAppender<ILoggingEvent> appender = new ListAppender<>() {
        @Override protected void append(ILoggingEvent event) { event.prepareForDeferredProcessing(); super.append(event); }
    };
    public LogCapture(String loggerName) {
        logger=(Logger)LoggerFactory.getLogger(loggerName);
        appender.setContext(logger.getLoggerContext()); appender.start(); logger.addAppender(appender);
    }
    public List<ILoggingEvent> events() { return List.copyOf(appender.list); }
    public String messages() { return String.join("\n",events().stream().map(event -> event.getFormattedMessage() + (event.getThrowableProxy()==null ? "" : "\n" + ThrowableProxyUtil.asString(event.getThrowableProxy()))).toList()); }
    @Override public void close() { logger.detachAppender(appender); appender.stop(); }
}
