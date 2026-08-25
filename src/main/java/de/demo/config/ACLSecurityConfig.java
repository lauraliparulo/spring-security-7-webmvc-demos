package de.demo.config;

import javax.sql.DataSource;

import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.expression.method.DefaultMethodSecurityExpressionHandler;
import org.springframework.security.access.expression.method.MethodSecurityExpressionHandler;
import org.springframework.security.acls.AclPermissionEvaluator;
import org.springframework.security.acls.domain.AclAuthorizationStrategyImpl;
import org.springframework.security.acls.domain.ConsoleAuditLogger;
import org.springframework.security.acls.domain.DefaultPermissionGrantingStrategy;
import org.springframework.security.acls.domain.SpringCacheBasedAclCache;
import org.springframework.security.acls.jdbc.BasicLookupStrategy;
import org.springframework.security.acls.jdbc.JdbcMutableAclService;
import org.springframework.security.acls.jdbc.LookupStrategy;
import org.springframework.security.acls.model.AclCache;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;



@Configuration
@EnableMethodSecurity
public class ACLSecurityConfig {

    // ✅ 1. Built-in cache (no dependencies required)
    @Bean
    public CacheManager cacheManager() {
        return new ConcurrentMapCacheManager("aclCache");
    }

    // ✅ 2. ACL cache
    @Bean
    public AclCache aclCache(CacheManager cacheManager) {
        return new SpringCacheBasedAclCache(
            cacheManager.getCache("aclCache"),
            new DefaultPermissionGrantingStrategy(new ConsoleAuditLogger()),
            new AclAuthorizationStrategyImpl(
                new SimpleGrantedAuthority("ROLE_ADMIN")
            )
        );
    }

    // ✅ 3. LookupStrategy
    @Bean
    public LookupStrategy lookupStrategy(DataSource dataSource,
                                         AclCache aclCache) {

        return new BasicLookupStrategy(
            dataSource,
            aclCache,
            new AclAuthorizationStrategyImpl(
                new SimpleGrantedAuthority("ROLE_ADMIN")
            ),
            new ConsoleAuditLogger()
        );
    }

    // ✅ 4. ACL service
    @Bean
    public JdbcMutableAclService aclService(DataSource dataSource,
                                            LookupStrategy lookupStrategy,
                                            AclCache aclCache) {

        JdbcMutableAclService service = new JdbcMutableAclService(
            dataSource,
            lookupStrategy,
            aclCache
        );

        // H2 2.x no longer exposes IDENTITY/SCOPE_IDENTITY/LASTVAL consistently.
        // For this demo app, resolve the inserted row using table-local max id.
        service.setClassIdentityQuery("SELECT MAX(id) FROM acl_class");
        service.setSidIdentityQuery("SELECT MAX(id) FROM acl_sid");

        return service;
    }

    // ✅ 5. Method security integration
    @Bean
    public MethodSecurityExpressionHandler expressionHandler(
            JdbcMutableAclService aclService) {

        DefaultMethodSecurityExpressionHandler handler =
            new DefaultMethodSecurityExpressionHandler();

        handler.setPermissionEvaluator(
            new AclPermissionEvaluator(aclService)
        );

        return handler;
    }
}
