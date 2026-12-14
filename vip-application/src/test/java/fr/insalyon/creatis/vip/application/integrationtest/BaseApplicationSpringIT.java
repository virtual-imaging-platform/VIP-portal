package fr.insalyon.creatis.vip.application.integrationtest;

import fr.insalyon.creatis.moteur.plugins.workflowsdb.dao.InputDAO;
import fr.insalyon.creatis.moteur.plugins.workflowsdb.dao.OutputDAO;
import fr.insalyon.creatis.moteur.plugins.workflowsdb.dao.WorkflowDAO;
import fr.insalyon.creatis.vip.application.server.business.*;
import fr.insalyon.creatis.vip.application.server.business.simulation.WorkflowEngineInstantiator;
import fr.insalyon.creatis.vip.core.integrationtest.database.BaseSpringIT;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Base class for vip-application integration test that add common properties for easy access The vip-application mocks
 * are configured in {@link SpringApplicationTestConfig}
 */
public class BaseApplicationSpringIT extends BaseSpringIT {

    // real business beans
    @Autowired
    protected EngineBusiness engineBusiness;
    @Autowired
    protected AppVersionBusiness appVersionBusiness;
    @Autowired
    protected TagBusiness tagBusiness;
    @Autowired
    protected ApplicationBusiness appBusiness;
    @Autowired
    protected ResourceBusiness resourceBusiness;
    @Autowired
    protected WorkflowBusiness workflowBusiness;
    @Autowired
    protected BoutiquesBusiness boutiquesBusiness;
    @Autowired
    protected WorkflowLaunchBusiness workflowLaunchBusiness;

    // mocked beans
    @Autowired
    protected WorkflowEngineInstantiator webServiceEngine;
    @Autowired
    protected WorkflowDAO workflowDAO;
    @Autowired
    protected OutputDAO outputDAO;
    @Autowired
    protected InputDAO inputDAO;

    // test helpers
    @Autowired
    protected SpringApplicationTestConfig.ApplicationTestConfigurer applicationTestConfigurer;

}
