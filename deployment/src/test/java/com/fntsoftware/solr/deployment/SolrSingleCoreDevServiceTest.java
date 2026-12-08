package com.fntsoftware.solr.deployment;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.quarkus.test.QuarkusExtensionTest;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.SolrQuery;
import org.apache.solr.common.SolrInputDocument;
import org.eclipse.microprofile.config.ConfigProvider;
import org.jboss.shrinkwrap.api.ShrinkWrap;
import org.jboss.shrinkwrap.api.asset.StringAsset;
import org.jboss.shrinkwrap.api.spec.JavaArchive;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class SolrSingleCoreDevServiceTest {

    @RegisterExtension
    static final QuarkusExtensionTest config = new QuarkusExtensionTest()
            .setArchiveProducer(() -> ShrinkWrap.create(JavaArchive.class)
                    .addAsResource(new StringAsset("""
                            quarkus.solr.enabled=true
                            quarkus.solr.devservices.core=single
                            """), "application.properties")
                    // A non-default config filename verifies that core.properties is preserved.
                    .addAsResource(new StringAsset("""
                            name=single
                            config=custom-solrconfig.xml
                            """), "solr/core.properties")
                    .addAsResource(new StringAsset(SolrMultiCoreDevServiceTest.SOLRCONFIG),
                            "solr/conf/custom-solrconfig.xml")
                    .addAsResource(new StringAsset(SolrMultiCoreDevServiceTest.SCHEMA), "solr/conf/schema.xml"));

    @Inject
    Instance<SolrClient> solrClient;

    @Test
    void shouldPreserveSingleCoreConfigurationAndAllowWrites() throws Exception {
        var url = ConfigProvider.getConfig().getConfigValue("quarkus.solr.url");
        assertEquals("DevServicesConfigSource", url.getSourceName(),
                "Writing test data requires quarkus.solr.url from the Solr Dev Service");
        SolrClient solr = solrClient.get();
        assertEquals(0, solr.ping().getStatus());
        SolrInputDocument document = new SolrInputDocument();
        document.addField("id", "single");
        solr.add(document);
        solr.commit();
        assertEquals("single", solr.query(new SolrQuery("*:*")).getResults().get(0).getFieldValue("id"));
    }
}
