package com.epam.training.infrastructure.web.server;

import com.epam.training.infrastructure.config.WebConfig;
import com.epam.training.infrastructure.web.filter.RequestLoggingFilter;
import lombok.extern.slf4j.Slf4j;
import org.apache.catalina.Context;
import org.apache.catalina.Wrapper;
import org.apache.catalina.startup.Tomcat;
import org.apache.tomcat.util.descriptor.web.FilterDef;
import org.apache.tomcat.util.descriptor.web.FilterMap;
import org.springframework.context.ApplicationContext;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.DispatcherServlet;
import java.nio.file.Files;
import java.nio.file.Path;

@Slf4j
public class EmbeddedTomcatServer {
    
    private final Tomcat tomcat;

    public EmbeddedTomcatServer(ApplicationContext rootContext, int port) throws Exception {
        tomcat = new Tomcat();

        Path baseDirectory = Files.createTempDirectory("gym-system-tomcat-");
        Path documentBase = Files.createDirectory(baseDirectory.resolve("webapp"));

        tomcat.setBaseDir(baseDirectory.toString());
        tomcat.setPort(port);
        tomcat.getConnector();

        Context servletContext = tomcat.addContext("", documentBase.toString());
        servletContext.setParentClassLoader(EmbeddedTomcatServer.class.getClassLoader());

        AnnotationConfigWebApplicationContext webContext = new AnnotationConfigWebApplicationContext();
        webContext.setParent(rootContext);
        webContext.register(WebConfig.class);

        DispatcherServlet dispatcherServlet = new DispatcherServlet(webContext);
        Wrapper servlet = Tomcat.addServlet(servletContext, "dispatcherServlet", dispatcherServlet);

        servlet.setLoadOnStartup(1);
        servletContext.addServletMapping("/", "dispatcherServlet");

        registerFilters(servletContext);
    }

    private void registerFilters(Context context) {
        FilterDef filterDef = new FilterDef();
        filterDef.setFilterName("requestLoggingFilter");
        filterDef.setFilterClass(RequestLoggingFilter.class.getName());
        filterDef.setFilter(new RequestLoggingFilter());

        context.addFilterDef(filterDef);

        FilterMap filterMap = new FilterMap();
        filterMap.setFilterName("requestLoggingFilter");
        filterMap.addURLPattern("/api/*");
        filterMap.setDispatcher("REQUEST");

        context.addFilterMapBefore(filterMap);

        log.debug("Request logging filter registered successfully");
    }

    public void start() throws Exception {
        tomcat.start();
        log.info("Tomcat started on port {}", tomcat.getConnector().getLocalPort());
    }

    public void await() {
        tomcat.getServer().await();
    }

    public void stop() throws Exception {
        try {
            tomcat.stop();
        } finally {
            tomcat.destroy();
        }

        log.info("Tomcat stopped successfully");
    }
}