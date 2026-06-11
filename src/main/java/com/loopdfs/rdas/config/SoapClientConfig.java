package com.loopdfs.rdas.config;

import com.loopdfs.rdas.integration.generated.CountryInfoService;
import com.loopdfs.rdas.integration.generated.CountryInfoServiceSoapType;
import jakarta.xml.ws.BindingProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SoapClientConfig {

    private static final Logger log = LoggerFactory.getLogger(SoapClientConfig.class);

    @Value("${soap.client.connect-timeout:5000}")
    private int connectTimeout;

    @Value("${soap.client.read-timeout:10000}")
    private int readTimeout;

    @Value("${soap.client.endpoint-url:http://webservices.oorsprong.org/websamples.countryinfo/CountryInfoService.wso}")
    private String endpointUrl;

    @Bean
    public CountryInfoServiceSoapType countryInfoServiceSoapPort() {
        log.info("Initializing SOAP client: endpoint={}, connectTimeout={}ms, readTimeout={}ms",
                endpointUrl, connectTimeout, readTimeout);

        CountryInfoService service = new CountryInfoService();
        CountryInfoServiceSoapType port = service.getCountryInfoServiceSoap();

        BindingProvider bp = (BindingProvider) port;
        bp.getRequestContext().put(BindingProvider.ENDPOINT_ADDRESS_PROPERTY, endpointUrl);
        bp.getRequestContext().put("com.sun.xml.ws.connect.timeout", connectTimeout);
        bp.getRequestContext().put("com.sun.xml.ws.request.timeout", readTimeout);

        return port;
    }
}
