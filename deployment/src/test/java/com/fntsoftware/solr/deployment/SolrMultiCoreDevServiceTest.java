package com.fntsoftware.solr.deployment;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.quarkus.test.QuarkusExtensionTest;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import org.apache.solr.client.solrj.SolrQuery;
import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.common.SolrInputDocument;
import org.eclipse.microprofile.config.ConfigProvider;
import org.jboss.shrinkwrap.api.ShrinkWrap;
import org.jboss.shrinkwrap.api.asset.StringAsset;
import org.jboss.shrinkwrap.api.spec.JavaArchive;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class SolrMultiCoreDevServiceTest {

    static final String SOLRCONFIG = """
            <config>
              <luceneMatchVersion>9.6.1</luceneMatchVersion>
              <directoryFactory name="DirectoryFactory" class="${solr.directoryFactory:solr.NRTCachingDirectoryFactory}"/>
              <schemaFactory class="ClassicIndexSchemaFactory"/>
              <updateHandler class="solr.DirectUpdateHandler2"/>
              <requestHandler name="/update" class="solr.UpdateRequestHandler"/>
              <requestHandler name="/select" class="solr.SearchHandler"/>
              <requestHandler name="/admin/ping" class="solr.PingRequestHandler">
                <lst name="invariants">
                  <str name="q">*:*</str>
                </lst>
              </requestHandler>
            </config>
            """;

    static final String SCHEMA = """
            <schema name="test" version="1.6">
              <fieldType name="string" class="solr.StrField"/>
              <field name="id" type="string" indexed="true" stored="true" required="true"/>
              <uniqueKey>id</uniqueKey>
            </schema>
            """;

    @RegisterExtension
    static final QuarkusExtensionTest config = new QuarkusExtensionTest()
            .setArchiveProducer(() -> ShrinkWrap.create(JavaArchive.class)
                    .addAsResource(new StringAsset("""
                            quarkus.solr.enabled=true
                            quarkus.solr.devservices.cores.repositem.config-path=solr/repositem
                            quarkus.solr.devservices.cores.reposxml.config-path=solr/reposxml
                            """), "application.properties")
                    .addAsResource(new StringAsset("""
                            name=repositem
                            """), "solr/repositem/core.properties")
                    .addAsResource(new StringAsset(SOLRCONFIG), "solr/repositem/conf/solrconfig.xml")
                    .addAsResource(new StringAsset(SCHEMA), "solr/repositem/conf/schema.xml")
                    .addAsResource(new StringAsset("""
                            name=reposxml
                            """), "solr/reposxml/core.properties")
                    .addAsResource(new StringAsset(SOLRCONFIG), "solr/reposxml/conf/solrconfig.xml")
                    .addAsResource(new StringAsset(SCHEMA), "solr/reposxml/conf/schema.xml"));

    @Inject
    @Named("repositem")
    Instance<SolrClient> repositemClient;

    @Inject
    @Named("reposxml")
    Instance<SolrClient> reposxmlClient;

    @Test
    void shouldStartSolrWithMultipleCores() throws Exception {
        SolrClient repositem = devServiceClient("quarkus.solr.clients.repositem.url", repositemClient);
        SolrClient reposxml = devServiceClient("quarkus.solr.clients.reposxml.url", reposxmlClient);
        assertEquals(0, repositem.ping().getStatus());
        assertEquals(0, reposxml.ping().getStatus());

        SolrInputDocument item = new SolrInputDocument();
        item.addField("id", "item");
        repositem.add(item);
        repositem.commit();
        SolrInputDocument xml = new SolrInputDocument();
        xml.addField("id", "xml");
        reposxml.add(xml);
        reposxml.commit();

        // Both cores must be writable and keep their data separate after copying the configuration.
        var items = repositem.query(new SolrQuery("*:*")).getResults();
        var elements = reposxml.query(new SolrQuery("*:*")).getResults();
        assertEquals(1, items.getNumFound());
        assertEquals(1, elements.getNumFound());
        assertEquals("item", items.get(0).getFieldValue("id"));
        assertEquals("xml", elements.get(0).getFieldValue("id"));
    }

    private static SolrClient devServiceClient(String urlProperty, Instance<SolrClient> client) {
        var url = ConfigProvider.getConfig().getConfigValue(urlProperty);
        assertEquals("DevServicesConfigSource", url.getSourceName(),
                "Writing test data requires " + urlProperty + " from the Solr Dev Service");
        return client.get();
    }
}
