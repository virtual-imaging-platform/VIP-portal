package fr.insalyon.creatis.vip.core.integrationtest.database;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;

import fr.insalyon.creatis.grida.client.GRIDAClient;
import fr.insalyon.creatis.grida.client.GRIDAClientException;
import fr.insalyon.creatis.vip.core.client.VipException;
import fr.insalyon.creatis.vip.core.client.view.util.CountryCode;
import fr.insalyon.creatis.vip.core.integrationtest.utils.JndiTestConfigLoader;
import fr.insalyon.creatis.vip.core.models.Group;
import fr.insalyon.creatis.vip.core.models.GroupType;
import fr.insalyon.creatis.vip.core.models.User;
import fr.insalyon.creatis.vip.core.server.SpringCoreConfig;
import fr.insalyon.creatis.vip.core.server.business.AuthenticationBusiness;
import fr.insalyon.creatis.vip.core.server.business.EmailBusiness;
import fr.insalyon.creatis.vip.core.server.business.GroupBusiness;
import fr.insalyon.creatis.vip.core.server.business.ProxyBusiness;
import fr.insalyon.creatis.vip.core.server.business.Server;
import fr.insalyon.creatis.vip.core.server.business.TermsOfUseBusiness;
import fr.insalyon.creatis.vip.core.server.business.UserBusiness;
import fr.insalyon.creatis.vip.core.server.dao.DAOException;
import fr.insalyon.creatis.vip.core.server.security.session.SessionAuthenticationProvider;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.function.Supplier;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer.OrderAnnotation;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.jdbc.JdbcTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallbackWithoutResult;
import org.springframework.transaction.support.TransactionTemplate;

/*
    Use simple jndi to configure an h2 in-memory database and verify :
    - spring and database config
    - transaction and connection management
    - automatic database creation on first launch
    - database not overridden on next launches

    This allows to test the database with jndi to be as close as possible from
    production configuration. Unfortunately, jndi configuration is complicated
    in automatic testing and the jndi.properties file needs an absolute path, which is not
    possible for a versioned and shared projects. This is disabled but project
    members are invited to temporally activate it and edit the jndi.properties
    in case of database issue to investigate.

    The SpringDatabaseIT is very close as this one and works on an h2 in-memory
    database without jndi, and should be enough to detect most database issues
    in a automatic way
 */
@SpringJUnitWebConfig(SpringCoreConfig.class) // launch all spring environment for testing, also take test bean though
                                              // automatic package scan
@TestPropertySource(properties = {"db.tableEngine=", // to disable the default mysql/innodb engine on database init
        "db.jsonType=TEXT"}) // to workaround h2/mysql differences on JSON type
@TestMethodOrder(OrderAnnotation.class)
@ActiveProfiles({"jndi-db", "test"}) // to use default jndi datasource but avoid default server config
public class SpringJndiIT {

    @Autowired
    private ProxyBusiness configurationBusiness;
    @Autowired
    private UserBusiness userBusiness;
    @Autowired
    private TermsOfUseBusiness termsOfUseBusiness;
    @Autowired
    private DataSource dataSource;
    @Autowired
    private PlatformTransactionManager transactionManager;
    @Autowired
    private DataSource lazyDataSource;
    @Autowired
    private EmailBusiness emailBusiness;
    @Autowired
    private GRIDAClient gridaClient;
    @Autowired
    private GroupBusiness groupBusiness;
    @Autowired
    private Server server;
    @Autowired
    private AuthenticationBusiness authenticationBusiness;

    public void setAdminContext() throws VipException, GRIDAClientException {
        SessionAuthenticationProvider provider = new SessionAuthenticationProvider();
        User adminUser = userBusiness.getUserWithGroups(server.getAdminEmail());

        SecurityContextHolder.getContext().setAuthentication(provider.createAuthenticationFromUser(adminUser));
    }

    @BeforeAll
    static public void setup() throws Exception {
        JndiTestConfigLoader.load();
    }

    /*
     * First launch
     */
    @Test
    @Order(1)
    public void testJNDIConfig() throws VipException, GRIDAClientException {
        setAdminContext();
        // verify the vip-support group created on init is present
        assertNotNull(configurationBusiness);
        List<Group> groups = groupBusiness.get();
        assertEquals(0, groups.size());

        final Connection[] firstTransactionConnections = new Connection[2];
        // check that a connection is shared in a transaction
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
        transactionTemplate.execute(new TransactionCallbackWithoutResult() {
            @Override
            protected void doInTransactionWithoutResult(TransactionStatus status) {
                firstTransactionConnections[0] = DataSourceUtils.getConnection(dataSource);
                firstTransactionConnections[1] = DataSourceUtils.getConnection(dataSource);
            }
        });
        assertEquals(firstTransactionConnections[0], firstTransactionConnections[1]);

        // check that a connection is not shared outside a transaction
        Connection connection1 = DataSourceUtils.getConnection(dataSource);
        Connection connection2 = DataSourceUtils.getConnection(dataSource);
        assertNotEquals(connection1, connection2);
    }

    /*
     * Add a group (there is already one after init)
     */
    @Test
    @Order(2)
    public void addNewGroup() throws VipException, GRIDAClientException {
        setAdminContext();
        List<Group> groups = groupBusiness.get();
        assertEquals(0, groups.size());
        groupBusiness.add(new Group("test group", true, GroupType.RESOURCE));
        groups = groupBusiness.get();
        assertEquals(1, groups.size());
    }

    /*
     * Verify the group is still there
     */
    @Test
    @Order(3)
    public void isGroupStillThere() throws VipException, GRIDAClientException {
        setAdminContext();
        List<Group> groups = groupBusiness.get();
        assertEquals(1, groups.size());
    }

    /*
     * Restart spring, group should still be there
     */
    @Test
    @Order(4)
    @DirtiesContext(methodMode = DirtiesContext.MethodMode.BEFORE_METHOD) // to restart spring
    public void isGroupStillThereAfterRestart() throws VipException, GRIDAClientException {
        setAdminContext();
        List<Group> groups = groupBusiness.get();
        assertEquals(1, groups.size());
    }

    @Test
    @Order(5)
    public void shouldRollbackWithRuntimeException() throws VipException, GRIDAClientException, DAOException {
        testRollbackInTransaction(new RuntimeException(""), true);
    }

    @Test
    @Order(6)
    public void shouldNotRollbackWithCheckedException() throws VipException, GRIDAClientException, DAOException {
        testRollbackInTransaction(new VipException(""), false);
    }

    private void testRollbackInTransaction(Exception exception, boolean shouldRollback)
            throws VipException, GRIDAClientException, DAOException {
        setAdminContext();

        JdbcTemplate jdbcTemplate = new JdbcTemplate(lazyDataSource);
        Supplier<Integer> countUser = () -> JdbcTestUtils.countRowsInTable(jdbcTemplate, "VIPUsers");
        Mockito.doReturn(new String[]{"test@admin.test"}).when(emailBusiness).getAdministratorsEmails();

        String testEmail = "test@email.fr";
        assertEquals(1, countUser.get());
        User user = createUser(testEmail);
        // verify initial user + new one are there
        assertEquals(2, countUser.get());
        // Now we will remove an user, and throw an exception when an email is sent at the end
        // we will check if the user is still present or not after to see if the transaction have been rollbacked
        Mockito.doAnswer(invocation -> {
            // but before, verify the user has well been deleted
            assertEquals(1, countUser.get());
            throw exception;
        }).when(emailBusiness).sendEmailToAdmins(any(), any(), anyBoolean(), any());

        Exception exceptionCatched = null;
        try {
            userBusiness.remove(user.getId(), true);
        } catch (Exception ex) {
            exceptionCatched = ex;
        }
        Mockito.reset(emailBusiness);
        assertEquals(exception, exceptionCatched);
        assertEquals(shouldRollback ? 2 : 1, countUser.get());
        if (shouldRollback) {
            // clean if necessary
            userBusiness.remove(user.getId(), false);
        }
        assertEquals(1, countUser.get());
    }

    private User createUser(String testEmail) throws GRIDAClientException, VipException {
        User newUser = new User("firstName", "LastName", testEmail, "Test institution", CountryCode.fr);
        newUser.setPassword("testPassword");
        Mockito.when(gridaClient.exist(anyString())).thenReturn(true, false);
        return authenticationBusiness.signup(newUser, "");
    }

    @Test
    @Order(7)
    public void shouldHandleConnectionCreationIssue() throws SQLException {
        // as connection are lazy, connections are created when they are actually called
        // and not when the connection is obtained through spring and so errors cause SqlException
        // and not spring DataAccessException
        JdbcTemplate jdbcTemplate = new JdbcTemplate(lazyDataSource);
        // close the datasource to make the next request fail
        try {
            jdbcTemplate.execute("SHUTDOWN");
        } catch (Exception e) {
            e.printStackTrace();
        }
        assertThrows(VipException.class, () -> termsOfUseBusiness.add());
    }
}
