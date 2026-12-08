package com.fntsoftware.solr.deployment;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.test.QuarkusExtensionTest;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import org.apache.solr.client.solrj.SolrClient;
import org.eclipse.microprofile.config.ConfigProvider;
import org.jboss.shrinkwrap.api.ShrinkWrap;
import org.jboss.shrinkwrap.api.asset.StringAsset;
import org.jboss.shrinkwrap.api.spec.JavaArchive;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class SolrNamedClientTest {

    @RegisterExtension
    static final QuarkusExtensionTest config = new QuarkusExtensionTest()
            .setArchiveProducer(() -> ShrinkWrap.create(JavaArchive.class)
                    .addAsResource(new StringAsset("""
                            quarkus.solr.enabled=true
                            quarkus.solr.devservices.enabled=false
                            # An enabled Dev Service would try to load this core.
                            quarkus.solr.devservices.cores.local.config-path=must-not-be-loaded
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
    void shouldResolveNamedSolrClientsWithDevServiceDisabled() {
        assertTrue(repositem.isResolvable());
        assertTrue(reposxml.isResolvable());
        assertTrue(ConfigProvider.getConfig()
                .getOptionalValue("quarkus.solr.clients.local.url", String.class).isEmpty());
    }
}
