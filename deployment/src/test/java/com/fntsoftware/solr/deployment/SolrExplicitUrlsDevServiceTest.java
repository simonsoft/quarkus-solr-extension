package com.fntsoftware.solr.deployment;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.test.QuarkusExtensionTest;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import org.apache.solr.client.solrj.SolrClient;
import org.jboss.shrinkwrap.api.ShrinkWrap;
import org.jboss.shrinkwrap.api.asset.StringAsset;
import org.jboss.shrinkwrap.api.spec.JavaArchive;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class SolrExplicitUrlsDevServiceTest {

    @RegisterExtension
    static final QuarkusExtensionTest config = new QuarkusExtensionTest()
            .setArchiveProducer(() -> ShrinkWrap.create(JavaArchive.class)
                    .addAsResource(new StringAsset("""
                            quarkus.solr.enabled=true
                            quarkus.solr.devservices.cores.repositem.config-path=not-used/repositem
                            quarkus.solr.devservices.cores.reposxml.config-path=not-used/reposxml
                            quarkus.solr.clients.repositem.url=http://localhost:1/solr/repositem
                            quarkus.solr.clients.reposxml.url=http://localhost:1/solr/reposxml
                            """), "application.properties"));

    @Inject
    @Named("repositem")
    Instance<SolrClient> repositem;

    @Inject
    @Named("reposxml")
    Instance<SolrClient> reposxml;

    @Test
    void shouldSkipDevServiceWhenEveryCoreHasAnExplicitUrl() {
        assertTrue(repositem.isResolvable());
        assertTrue(reposxml.isResolvable());
    }
}
