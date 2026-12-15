package fr.insalyon.creatis.vip.core.integrationtest;

import static fr.insalyon.creatis.vip.core.client.view.user.UserLevel.Beginner;
import static fr.insalyon.creatis.vip.core.client.view.user.UserLevel.Developer;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.insalyon.creatis.grida.client.GRIDAClientException;
import fr.insalyon.creatis.vip.core.client.VipException;
import fr.insalyon.creatis.vip.core.client.view.CoreConstants;
import fr.insalyon.creatis.vip.core.client.view.util.CountryCode;
import fr.insalyon.creatis.vip.core.integrationtest.database.BaseSpringIT;
import fr.insalyon.creatis.vip.core.models.Group;
import fr.insalyon.creatis.vip.core.models.GroupType;
import fr.insalyon.creatis.vip.core.models.User;
import fr.insalyon.creatis.vip.core.server.business.CoreUtil;
import fr.insalyon.creatis.vip.core.server.business.PasswordBusiness;
import fr.insalyon.creatis.vip.core.server.business.SessionBusiness;
import fr.insalyon.creatis.vip.core.server.business.TermsOfUseBusiness;
import fr.insalyon.creatis.vip.core.server.dao.DAOException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.apache.commons.lang.StringUtils;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;

public class UsersAndGroupsIT extends BaseSpringIT {
    private User user5;

    @Autowired
    private TermsOfUseBusiness termsOfUseBusiness;
    @Autowired
    private PasswordBusiness passwordBusiness;
    @Autowired
    private SessionBusiness sessionBusiness;

    @BeforeEach
    @Override
    public void setUp() throws Exception {
        super.setUp();
        setAdminContext();

        // Create test group
        group1 = new Group("group1", true, GroupType.getDefault());
        group2 = new Group("group2", false, GroupType.getDefault());

        asAdminContext(() -> {
            groupBusiness.add(group1);
            groupBusiness.add(group2);
        });

        // Create test users
        createUserInGroup(emailUser1, "suffix1", "group1");
        createUserInGroup(emailUser2, "suffix2", "group1");
        createUserInGroup(emailUser3, "suffix3", "group1");
        createUserInGroup(emailUser4, "suffix4", "group2");

        asAdminContext(() -> {
            user1 = userBusiness.getUser(emailUser1);
            user2 = userBusiness.getUser(emailUser2);
            user3 = userBusiness.getUser(emailUser3);
            user4 = userBusiness.getUser(emailUser4);
        });

        // Create a very complete test users
        final Timestamp now = new Timestamp(System.currentTimeMillis());
        user5 = new User(CoreUtil.createUUID(), "firstName", "lastName", "email5@test.fr", "nextEmail@test.fr",
                "institution", false, "code", "folder", "session", now, now, Beginner, CountryCode.fr, 1, now, now, 0,
                false, null);
        user5.setPassword("password");
        createUserInGroup("email5@test.fr", "suffix5", "group2");

        Map<Group, CoreConstants.GROUP_ROLE> groups = new HashMap<>();
        groups.put(group1, CoreConstants.GROUP_ROLE.User);
        // Affect groups to users
        user1.setGroups(groups);
        user2.setGroups(groups);
        user3.setGroups(groups);

        groups = new HashMap<>();
        groups.put(group2, CoreConstants.GROUP_ROLE.Admin);
        // Affect groups to user
        user4.setGroups(groups);

        setAdminContext();
    }

    @Test
    public void testInitialization() throws VipException {
        assertEquals(2, groupBusiness.get().size(), "incorrect groups number");// group1 + group2
        assertEquals(6, userBusiness.getUsers().size(), "incorrect users number");// Created users + admin
        assertEquals(1, user5.getMaxRunningSimulations(), "incorrect max running simulations");// Created users + admin
    }

    /*
     * *****************************************************************************************************************
     * *****************************
     */
    /*
     * ************************************************************** create and add user
     * ***********************************************************
     */
    /*
     * *****************************************************************************************************************
     * *****************************
     */

    @Test
    public void testCreateUser() throws VipException, GRIDAClientException {
        clearContext();
        // try all the constructors
        User user6 = new User("firstName", "lastName", "email9@test.fr", "institution", CountryCode.fr);
        user6.setPassword("password");
        user6 = authenticationBusiness.signup(user6, "");

        // Check users number
        assertRowsNbInTable("VIPUsers", 7);
    }

    @Test
    public void testCatchExistingEmailCreateUser() {
        Exception exception = assertThrows(VipException.class, () -> createUser(emailUser4, "suffix0"));
        // INSERT + existing primary key groupName => Unique index or primary key violation
        assertTrue(StringUtils.contains(exception.getMessage(),
                "There is an existing account associated with the email: test4@test.fr or with the first name,last name: test firstName suffix0,test lastName suffix0"));
    }

    /*
     * *****************************************************************************************************************
     * *****************************
     */
    /*
     * ***************************************************************** create group
     * ***************************************************************
     */
    /*
     * *****************************************************************************************************************
     * *****************************
     */

    @Test
    public void testCreateGroup() throws DAOException, VipException {
        Group group = new Group("group3", true, GroupType.APPLICATION);
        groupBusiness.add(group);
        assertNotNull(groupBusiness.get("group3"));
    }

    @Test
    public void testCatchCreateGroupAlreadyExisting() {
        Group group = new Group("group1", true, GroupType.APPLICATION);

        Exception exception = assertThrows(VipException.class, () -> groupBusiness.add(group));
        // INSERT + existing primary key groupName => Unique index or primary key violation
        assertTrue(StringUtils.contains(exception.getMessage(), "A group named group1 already exists"));
    }

    @Test
    public void testThrowCreateExistingAutoGroup() throws VipException {
        Group group = new Group("test_a", true, GroupType.APPLICATION, true);
        Group groupBis = new Group("test_ab", true, GroupType.APPLICATION, true);
        Group groupR = new Group("test_a_R", true, GroupType.RESOURCE, true);

        groupBusiness.add(groupR);
        groupBusiness.add(group);
        assertThrows(VipException.class, () -> groupBusiness.add(groupBis));

        groupBis.setAuto(false);
        groupBusiness.add(groupBis);
        groupBis.setAuto(true);
        assertThrows(VipException.class, () -> groupBusiness.update(groupBis.getName(), groupBis));
    }

    /*
     * *****************************************************************************************************************
     * *****************************
     */
    /*
     * ******************************************************************* get group
     * ****************************************************************
     */
    /*
     * *****************************************************************************************************************
     * *****************************
     */

    @Test
    public void testCatchGetGroup() throws VipException {
        Group group = groupBusiness.get(nameGroup1);
        Assertions.assertEquals(nameGroup1, group.getName(), "Incorrect group name");
        assertTrue(group.isPublicGroup(), "Incorrect group privacy");
    }

    @Test
    public void testCatchGetNonExistentGroup() throws VipException {
        assertNull(groupBusiness.get("group3"));
    }

    /*
     * *****************************************************************************************************************
     * *****************************
     */
    /*
     * ******************************************************************* get group
     * ****************************************************************
     */
    /*
     * *****************************************************************************************************************
     * *****************************
     */

    @Test
    public void testCatchGetGroups() throws VipException {
        List<Group> groups = groupBusiness.get();
        Assertions.assertEquals(2, groups.size(), "Incorrect groups number");// group1, group2
    }

    /*
     * *****************************************************************************************************************
     * *****************************
     */
    /*
     * **************************************************************** update group
     * ****************************************************************
     */
    /*
     * *****************************************************************************************************************
     * *****************************
     */

    @Test
    public void testUpdateGroup() throws VipException {
        Group group = groupBusiness.get(nameGroup1);
        group.setPublicGroup(false);
        group.setName("group_name_updated");
        group.setType(GroupType.RESOURCE);
        groupBusiness.update(nameGroup1, group);

        Group updatedGroup = groupBusiness.get("group_name_updated");
        assertEquals("group_name_updated", updatedGroup.getName(), "Incorrect group name");
        assertEquals(GroupType.RESOURCE, updatedGroup.getType(), "Incorrect group type");
        assertFalse(updatedGroup.isPublicGroup(), "Incorrect group privacy");
    }

    @Test
    public void testCatchUpdateNonExistentGroup() throws VipException {
        Group group = new Group();
        group.setPublicGroup(false);
        group.setName("group_name_updated");
        group.setType(GroupType.getDefault());
        // UPDATE + nonExistent primary key group name => no exception
        // We decided not to add an exception because if this occurs, it will not create problem, just no row will be
        // updated
        groupBusiness.update("non existent group", group);
    }
    /*
     * *****************************************************************************************************************
     * *****************************
     */
    /*
     * ************************************************************** get group
     * *************************************************************
     */
    /*
     * *****************************************************************************************************************
     * *****************************
     */

    @Test
    public void testUpdateNonExistentGroup() throws VipException {
        // SELECT + nonExistent foreign key / part of primary key groupName => no exception
        // We decided not to add an exception because if this occurs, it will not create problem, just no row will be
        // selected
        assertNull(groupBusiness.get("nonExistent_group"));
    }

    /*
     * *****************************************************************************************************************
     * *****************************
     */
    /*
     * ************************************************************** add user to group
     * *************************************************************
     */
    /*
     * *****************************************************************************************************************
     * *****************************
     */

    @Test
    public void testAddUserToGroup() throws VipException {
        userBusiness.addUserToGroup(emailUser4, nameGroup1);

        List<String> emails = userBusiness.getUsersFromGroup(nameGroup1).stream().map(User::getEmail)
                .collect(Collectors.toList());

        Assertions.assertEquals(4, emails.size(), "incorrect number of users in the group");
        Assertions.assertTrue(emails.containsAll(Arrays.asList(emailUser1, emailUser2, emailUser3, emailUser4)),
                "Incorrect group message receivers");

    }

    @Test
    public void testCatchNonExistentUserAddUserToGroup() {
        Exception exception = assertThrows(VipException.class,
                () -> userBusiness.addUserToGroup("nonExistent user", nameGroup1));
        // INSERT + nonExistent foreign key / part of primary key groupName => user email
        assertTrue(StringUtils.contains(exception.getMessage(), "Referential integrity constraint violation"));
    }

    @Test
    public void testCatchNonExistentGroupAddUserToGroup() {

        Exception exception = assertThrows(VipException.class,
                () -> userBusiness.addUserToGroup(emailUser4, "nonExistent group"));

        // INSERT + nonExistent foreign key / part of primary key groupName => violation
        assertTrue(StringUtils.contains(exception.getMessage(), "Referential integrity constraint violation"));

    }

    /*
     * *****************************************************************************************************************
     * *****************************
     */
    /*
     * ****************************************************************** remove user
     * ***************************************************************
     */
    /*
     * *****************************************************************************************************************
     * *****************************
     */

    @Test
    public void testCatchRemoveUser() throws VipException {
        userBusiness.remove(user1.getId(), false);
        assertRowsNbInTable("VIPUsers", 5);
    }

    @Test
    public void testCatchRemoveNonExistentUser() {
        Exception exception = assertThrows(VipException.class, () -> userBusiness.remove("nonExistent user", false)

        );
        // getUser is called and had an exception before the beginning of the internship
        assertTrue(StringUtils.contains(exception.getMessage(),
                "Entity of type 'User' named 'nonExistent user' not found (Error code 1000)"));
    }

    /*
     * *****************************************************************************************************************
     * *****************************
     */
    /*
     * ***************************************************************** remove group
     * ***************************************************************
     */
    /*
     * *****************************************************************************************************************
     * *****************************
     */

    @Test
    public void testRemoveGroup() throws VipException {
        groupBusiness.remove(nameGroup1);
        Assertions.assertEquals(1, groupBusiness.get().size(), "incorrect groups number");
    }

    @Test
    public void testCatchRemoveNonExistentGroup() throws VipException {
        // DELETE + nonExistent foreign key / part of primary key groupName => no exception
        // We decided not to add an exception because if this occurs, it will not create problem, just no row will be
        // deleted
        groupBusiness.remove("nonExistent group");
        Assertions.assertEquals(2, groupBusiness.get().size(), "incorrect groups number");
    }

    /*
     * *****************************************************************************************************************
     * *****************************
     */
    /*
     * ************************************************************ remove user from group
     * **********************************************************
     */
    /*
     * *****************************************************************************************************************
     * *****************************
     */

    @Test
    public void testRemoveUserFromGroup() throws VipException {
        userBusiness.removeUserFromGroup(emailUser1, nameGroup1);

        List<String> emails = userBusiness.getUsersFromGroup(nameGroup1).stream().map(User::getEmail)
                .collect(Collectors.toList());

        Assertions.assertEquals(2, emails.size(), "incorrect number of users in the group");
        Assertions.assertTrue(emails.containsAll(Arrays.asList(emailUser2, emailUser3)),
                "Incorrect group message receivers");
    }

    /*
     * *****************************************************************************************************************
     * *****************************
     */
    /*
     * ************************************************************** get or create user
     * ************************************************************
     */
    /*
     * *****************************************************************************************************************
     * *****************************
     */

    @Test
    public void testGetOrCreateExistingUser() throws VipException, DAOException {
        User user = authenticationBusiness.getOrCreateUser(emailUser2, "test institution");

        Assertions.assertEquals("test firstName suffix2", user.getFirstName(), "incorrect user firstname");
        Assertions.assertEquals("test lastName suffix2", user.getLastName(), "incorrect user firstname");

    }

    @Test
    public void testGetOrCreateNonExistentUser() throws VipException, DAOException {
        authenticationBusiness.getOrCreateUser("nonExistentUser@test.fr", "institution");

        // verify entry numbers in VIPUsers table
        assertRowsNbInTable("VIPUsers", 7);
    }

    @Test
    public void testGetOrCreateIncorrectEmailUser() throws VipException {
        Exception exception = assertThrows(VipException.class,
                () -> authenticationBusiness.getOrCreateUser("nonExistent_user", "institution"));
        // exception added because before the exception java.lang.StringIndexOutOfBoundsException was raised
        assertTrue(StringUtils.contains(exception.getMessage(), "The email nonExistent_user is invalid"));
    }

    /*
     * *****************************************************************************************************************
     * *****************************
     */
    /*
     * ********************************************************* get last update term of use
     * ********************************************************
     */
    /*
     * *****************************************************************************************************************
     * *****************************
     */

    @Test
    public void testGetLastUpdateTermOfUse() throws VipException {
        // a term-of-use update must be inserted at database creation
        Timestamp timestamp = termsOfUseBusiness.getLastUpdate();
        assertEquals(LocalDate.now(), timestamp.toLocalDateTime().toLocalDate(),
                "Missing default term of use in database");
    }

    /*
     * *****************************************************************************************************************
     * *****************************
     */
    /*
     * *************************************************************** get user api key
     * *************************************************************
     */
    /*
     * *****************************************************************************************************************
     * *****************************
     */

    @Test
    public void testCatchGetApiKeyNonExistentUser() {

        Exception exception = assertThrows(VipException.class, () -> userBusiness.getUserApikey("nonExistent_user"));
        assertTrue(StringUtils.contains(exception.getMessage(),
                "Looking for an apikey, but there is no user registered with the email: nonExistent_user"));
    }

    /*
     * *****************************************************************************************************************
     * *****************************
     */
    /*
     * ************************************************************* get user admin groups
     * **********************************************************
     */
    /*
     * *****************************************************************************************************************
     * *****************************
     */

    @Test
    public void testGetUserAdminGroups() throws VipException {
        Map<Group, CoreConstants.GROUP_ROLE> userGroups = userBusiness.getUserGroups(emailUser3);
        assertFalse(userGroups.isEmpty());

    }

    /*
     * *****************************************************************************************************************
     * *****************************
     */
    /*
     * *************************************************************** validate session
     * *************************************************************
     */
    /*
     * *****************************************************************************************************************
     * *****************************
     */

    @Test
    public void testValidateNonExistentSession() throws VipException {
        // SELECT + nonExistent primary key session => no exception
        // We decided not to add an exception because if this occurs, it will not create problem, just no row will be
        // selected
        assertFalse(sessionBusiness.validateSession(emailUser3, "nonExistent session"));
    }

    @Test
    public void testValidateNullSession() throws VipException {
        assertFalse(sessionBusiness.validateSession(emailUser3, null));
    }

    /*
     * *****************************************************************************************************************
     * *****************************
     */
    /*
     * *********************************************************** generate new user api key
     * ********************************************************
     */
    /*
     * *****************************************************************************************************************
     * *****************************
     */

    @Test
    public void testGenerateNewApiKeyUser() throws VipException {
        String newApiKey = userBusiness.generateNewUserApikey(emailUser3);
        assertEquals(userBusiness.getUserApikey(emailUser3), newApiKey, "Incorrect new user api key value");
    }

    @Test
    public void testCatchGenerateNewApiKeyNonExistentUser() {

        Exception exception = assertThrows(VipException.class,
                () -> userBusiness.generateNewUserApikey("nonExistent_user"));
        assertTrue(StringUtils.contains(exception.getMessage(),
                " Updating an apikey, but there is no user registered with the email: nonExistent_user"));
    }

    /*
     * *****************************************************************************************************************
     * *****************************
     */
    /*
     * ************************************************************** delete user api key
     * ***********************************************************
     */
    /*
     * *****************************************************************************************************************
     * *****************************
     */

    @Test
    public void testCatchDeleteApiKeyNonExistentUser() throws VipException {
        Exception exception = assertThrows(VipException.class, () -> userBusiness.deleteUserApikey("nonExistent_user"));

        assertTrue(StringUtils.contains(exception.getMessage(),
                "Updating an apikey, but there is no user registered with the email: nonExistent_user"));
    }

    /*
     * *****************************************************************************************************************
     * *****************************
     */
    /*
     * *************************************************************** get public groups
     * ************************************************************
     */
    /*
     * *****************************************************************************************************************
     * *****************************
     */

    @Test
    public void testGetPublicGroups() throws VipException {
        List<String> groupsNames = groupBusiness.getPublic().stream().map(Group::getName).collect(Collectors.toList());

        Assertions.assertEquals(1, groupsNames.size(), "incorrect number of public groups");
        Assertions.assertTrue(groupsNames.containsAll(List.of(nameGroup1)), "Incorrect public groups names");
    }

    /*
     * *****************************************************************************************************************
     * *****************************
     */
    /*
     * *************************************************************** get auto groups
     * ************************************************************
     */
    /*
     * *****************************************************************************************************************
     * *****************************
     */

    @Test
    public void testGetAutoGroups() throws VipException {
        Group auto = new Group("auto", true, GroupType.APPLICATION, true);
        Group nonauto = new Group("nonauto", true, GroupType.APPLICATION, false);

        groupBusiness.add(auto);
        groupBusiness.add(nonauto);

        List<Group> autoGroups = new ArrayList<>(userBusiness.getUserGroups(adminEmail).keySet());
        assertEquals(autoGroups.get(0).getName(), auto.getName());

    }

    /*
     * *****************************************************************************************************************
     * *****************************
     */
    /*
     * ***************************************************************** get user data
     * **************************************************************
     */
    /*
     * *****************************************************************************************************************
     * *****************************
     */

    @Test
    public void testGetUserData() throws VipException {
        User user = userBusiness.getUserData(emailUser4);
        Assertions.assertEquals("test firstName suffix4", user.getFirstName(), "incorrect user firstname");
        Assertions.assertEquals("test lastName suffix4", user.getLastName(), "incorrect user firstname");
    }

    @Test
    public void testCatchGetNonExistentUserData() {
        Exception exception = assertThrows(VipException.class, () -> userBusiness.getUserData("nonExistent_user"));

        // Exception added before the beginning of the internship
        assertTrue(StringUtils.contains(exception.getMessage(),
                "There is no user registered with the e-mail: nonExistent_user"));

    }

    @Test
    public void testCatchNonExistentUserRemoveGroup() throws VipException {
        // DELETE + nonExistent foreign key user email => no exception
        // We decided not to add an exception because if this occurs, it will not create problem, just no row will be
        // deleted
        groupBusiness.remove(nameGroup1);
        Assertions.assertEquals(1, groupBusiness.get().size(), "incorrect groups number");
    }

    /*
     * *****************************************************************************************************************
     * *****************************
     */
    /*
     * *********************************************************** get user properties groups
     * *******************************************************
     */
    /*
     * *****************************************************************************************************************
     * *****************************
     */

    @Test
    public void testGetUserPropertiesGroup() throws VipException {
        assertTrue(userBusiness.getUserPropertiesGroups(emailUser1).get(0)); // isPublic : group is public, it is
                                                                             // accessible to every user

        assertFalse(userBusiness.getUserPropertiesGroups(emailUser4).get(0));
    }

    /*
     * *****************************************************************************************************************
     * *****************************
     */
    /*
     * ****************************************************************** signin user
     * ***************************************************************
     */
    /*
     * *****************************************************************************************************************
     * *****************************
     */

    @Test
    public void testSigninUser() throws VipException {
        assertNotNull(authenticationBusiness.signin(emailUser3, "testPassword"));
    }

    @Test
    public void testCatchSigninUserWrongPassword() throws VipException {

        Exception exception = assertThrows(VipException.class,
                () -> authenticationBusiness.signin(emailUser3, "test wrong password"));

        // Exception added before the beginning of the internship
        assertTrue(StringUtils.contains(exception.getMessage(),
                "Authentication failed (email or password incorrect, or user is locked)"));

    }

    @Test
    public void testSigninWithoutResetingSessionUser() throws VipException {
        String session = userBusiness.getUser(emailUser3).getSession();
        assertNotNull(authenticationBusiness.signinWithoutResetingSession(emailUser3, "testPassword"));
        Assertions.assertEquals(session, userBusiness.getUser(emailUser3).getSession(), "incorrect session value");
    }

    /*
     * *****************************************************************************************************************
     * *****************************
     */
    /*
     * ******************************************************************** send email
     * **************************************************************
     */
    /*
     * *****************************************************************************************************************
     * *****************************
     */

    @Test
    public void testSendActivationCode() throws VipException {
        // Reset not to capture the calls to sendEmail in the Setup
        Mockito.reset(emailBusiness);

        // Capture email content
        ArgumentCaptor<String> emailContent = ArgumentCaptor.forClass(String.class);
        // Capture email recipient
        ArgumentCaptor<String[]> emailRecipients = ArgumentCaptor.forClass(String[].class);

        emailBusiness.sendActivationCode(emailUser1);
        Mockito.verify(emailBusiness).sendEmail(Mockito.anyString(), emailContent.capture(), emailRecipients.capture(),
                Mockito.eq(true), Mockito.anyString());

        // Check email content
        Assertions.assertTrue(emailContent.getValue().contains(user1.getFirstName()), "Incorrect user firstname");
        Assertions.assertTrue(emailContent.getValue().contains(user1.getLastName()), "Incorrect user lastname");
        // Check recipient
        Assertions.assertEquals(1, emailRecipients.getValue().length, "Incorrect length of recipients");
        Assertions.assertEquals(emailUser1, emailRecipients.getValue()[0], "Incorrect user recipient");
    }

    @Test
    public void testCatchSendActivationCode() throws VipException {
        Exception exception = assertThrows(VipException.class,
                () -> emailBusiness.sendActivationCode("nonExistentUser@test.fr"));

        // getUser is called and had an exception before the beginning of the internship
        Assertions.assertTrue(StringUtils.contains(exception.getMessage(),
                "There is no user registered with the e-mail: nonExistentUser@test.fr"));
    }

    @Test
    public void testSendResetCode() throws VipException {
        // Reset not to capture the calls to sendEmail in the Setup
        Mockito.reset(emailBusiness);

        // Capture email content
        ArgumentCaptor<String> emailContent = ArgumentCaptor.forClass(String.class);
        // Capture email recipient
        ArgumentCaptor<String[]> emailRecipients = ArgumentCaptor.forClass(String[].class);

        emailBusiness.sendResetCode(emailUser1);
        Mockito.verify(emailBusiness).sendEmail(Mockito.anyString(), emailContent.capture(), emailRecipients.capture(),
                Mockito.eq(true), Mockito.anyString());

        // Check email content
        Assertions.assertTrue(emailContent.getValue().contains(user1.getFirstName()), "Incorrect user firstname");
        Assertions.assertTrue(emailContent.getValue().contains(user1.getLastName()), "Incorrect user lastname");
        // Check recipient
        Assertions.assertEquals(1, emailRecipients.getValue().length, "Incorrect length of recipients");
        Assertions.assertEquals(emailUser1, emailRecipients.getValue()[0], "Incorrect user recipient");
    }

    @Test
    public void testCatchSendResetCode() throws VipException {
        Exception exception = assertThrows(VipException.class,
                () -> emailBusiness.sendResetCode("nonExistentUser@test.fr"));

        // getUser is called and had an exception before the beginning of the internship
        Assertions.assertTrue(StringUtils.contains(exception.getMessage(),
                "There is no user registered with the e-mail: nonExistentUser@test.fr"));
    }

    @Test
    public void testRequestNewEmail() throws VipException {
        // Reset not to capture the calls to sendEmail in the Setup
        Mockito.reset(emailBusiness);

        // Capture email content
        ArgumentCaptor<String> emailContent = ArgumentCaptor.forClass(String.class);
        // Capture email recipient
        ArgumentCaptor<String[]> emailRecipients = ArgumentCaptor.forClass(String[].class);

        emailBusiness.requestNewEmail(user2, "newEmail@test.fr");
        Mockito.verify(emailBusiness).sendEmail(Mockito.anyString(), emailContent.capture(), emailRecipients.capture(),
                Mockito.eq(true), Mockito.anyString());

        // Check email content
        Assertions.assertTrue(emailContent.getValue().contains(user2.getFirstName()), "Incorrect user firstname");
        Assertions.assertTrue(emailContent.getValue().contains(user2.getLastName()), "Incorrect user lastname");
        // Check recipient
        Assertions.assertEquals(1, emailRecipients.getValue().length, "Incorrect length of recipients");
        Assertions.assertEquals("newEmail@test.fr", emailRecipients.getValue()[0], "Incorrect user recipient");
        // Check update db
        Assertions.assertNotNull(userBusiness.getUser(emailUser2));
        Assertions.assertEquals("newEmail@test.fr", userBusiness.getUser(emailUser2).getNextEmail(),
                "Incorrect user next email");
    }

    @Test
    public void testSendContactEmail() throws VipException, DAOException {
        // Reset not to capture the calls to sendEmail in the Setup
        Mockito.reset(emailBusiness);

        // Capture email content
        ArgumentCaptor<String> emailContent = ArgumentCaptor.forClass(String.class);

        emailBusiness.sendContactMail(user1, "category", "subject", "comment");
        Mockito.verify(emailBusiness).sendEmailToAdmins(Mockito.anyString(), emailContent.capture(), Mockito.eq(true),
                Mockito.anyString());

        // Check email content
        Assertions.assertTrue(emailContent.getValue().contains(user1.getFirstName()), "Incorrect user firstname");
        Assertions.assertTrue(emailContent.getValue().contains(user1.getLastName()), "Incorrect user lastname");

    }

    /*
     * *****************************************************************************************************************
     * *****************************
     */
    /*
     * ****************************************************************** update user
     * ***************************************************************
     */
    /*
     * *****************************************************************************************************************
     * *****************************
     */

    @Test
    public void testUpdateUser() throws VipException {
        User user = userBusiness.getUser(emailUser1);
        user = new User(user.getId(), user.getFirstName(), user.getLastName());
        user.setFolder("folder_updated");
        userBusiness.update(user);
        User userUpdated = userBusiness.getUser(emailUser1);
        Assertions.assertEquals("folder_updated", userUpdated.getFolder(), "Incorrect user folder");
    }

    @Test
    public void testUpdateUserEmail() throws VipException {
        userBusiness.updateUserEmail(emailUser1, "newEmail@test.fr");

        // verify users number
        assertEquals(6, userBusiness.getUsers().size(), "incorrect users number");// Created users + admin

        // verify modified user infos
        Assertions.assertEquals("newEmail@test.fr", userBusiness.getUser("newEmail@test.fr").getEmail(),
                "incorrect email update user");
        Assertions.assertEquals("test firstName suffix1", userBusiness.getUser("newEmail@test.fr").getFirstName(),
                "incorrect first name update user");
    }

    @Test
    public void testCatchUpdateInexistantUserEmail() throws VipException {
        userBusiness.updateUserEmail("nonExistent email", "newEmail@test.fr");

        // verify users number
        assertEquals(6, userBusiness.getUsers().size(), "incorrect users number");// Created users + admin

        // verify modified user infos
        Exception exception = assertThrows(VipException.class,
                () -> Assertions.assertNull(userBusiness.getUser("newEmail@test.fr")));

        // getUser is called and had an exception before the beginning of the internship
        Assertions.assertTrue(StringUtils.contains(exception.getMessage(),
                "There is no user registered with the e-mail: newEmail@test.fr"));
    }

    @Test
    public void testUpdatePassword() throws VipException {
        passwordBusiness.update(userBusiness.getUser(emailUser1), "testPassword", "testPassword updated");

        // because getPassword() returns "", try to signin
        Assertions.assertEquals("", userBusiness.getUser(emailUser1).getPassword(), "incorrect password update user");
        authenticationBusiness.signin(emailUser1, "testPassword updated");
    }

    @Test
    public void testCatchUpdateWrongCurrentPassword() throws VipException {
        Exception exception = assertThrows(VipException.class, () -> passwordBusiness
                .update(userBusiness.getUser(emailUser1), "test password", "testPassword updated"));

        // Exception added before the beginning of the internship
        assertTrue(StringUtils.contains(exception.getMessage(), "The current password mismatch"));
    }

    @Test
    public void testSetRegistrationDate() throws VipException {
        Timestamp now = new Timestamp(System.currentTimeMillis());
        user1.setRegistration(now);
        Assertions.assertEquals(now, user1.getRegistration(), "incorrect registration date");

    }

    @Test
    public void testSetLastLogin() throws VipException {
        Timestamp now = new Timestamp(System.currentTimeMillis());
        user1.setLastLogin(now);
        Assertions.assertEquals(now, user1.getLastLogin(), "incorrect last login");

    }

    @Test
    public void testUpdateUserLastLogin() throws VipException, InterruptedException {
        authenticationBusiness.signin(emailUser1, "testPassword");
        Date date = user1.getLastLogin();
        userBusiness.updateUserLastLogin(emailUser1);
        Assertions.assertTrue(date.compareTo(userBusiness.getUser(emailUser1).getLastLogin()) < 0);
    }

    @Test
    public void testSetMaxRunningSimulations() throws VipException {

        user1.setMaxRunningSimulations(5);
        Assertions.assertEquals(5, user1.getMaxRunningSimulations(), "incorrect max running simulations");

    }

    @Test
    public void testSetCountryCode() throws VipException {

        user1.setCountryCode(CountryCode.us);
        Assertions.assertEquals(CountryCode.us, user1.getCountryCode(), "incorrect country code");

    }

    @Test
    public void testUpdateTermsOfUse() throws VipException {
        Date oldDateTermeOfUse = userBusiness.getUser(emailUser1).getTermsOfUse();
        userBusiness.updateTermsOfUse(emailUser1);
        Date newDateTermeOfUse = userBusiness.getUser(emailUser1).getTermsOfUse();

        Assertions.assertTrue(oldDateTermeOfUse.compareTo(newDateTermeOfUse) < 0);
    }

    @Test
    public void testUpdateLastUpdatePublication() throws VipException {
        Date oldDateTermeOfUse = userBusiness.getUser(emailUser1).getLastUpdatePublications();
        userBusiness.updateLastUpdatePublication(emailUser1);
        Date newDateTermeOfUse = userBusiness.getUser(emailUser1).getLastUpdatePublications();

        Assertions.assertTrue(oldDateTermeOfUse.compareTo(newDateTermeOfUse) < 0);
    }

    /*
     * *****************************************************************************************************************
     * *****************************
     */
    /*
     * ************************************************************** reset next email user
     * *********************************************************
     */
    /*
     * *****************************************************************************************************************
     * *****************************
     */

    @Test
    public void testResetNextEmail() throws VipException {
        userBusiness.resetNextEmail(emailUser1);

        // verify next email is null
        assertNull(userBusiness.getUser(emailUser1).getNextEmail(), "incorrect next email update user");
    }

    /*
     * *****************************************************************************************************************
     * *****************************
     */
    /*
     * ***************************************************************** get user names
     * *************************************************************
     */
    /*
     * *****************************************************************************************************************
     * *****************************
     */

    @Test
    public void testGetUserNames() throws VipException {
        List<String> userNames = userBusiness.getAllUserNames();
        Assertions.assertTrue(userNames.containsAll(List.of("test firstName suffix1 test lastName suffix1")),
                "Incorrect user names");
    }

    /*
     * *****************************************************************************************************************
     * *****************************
     */
    /*
     * ***************************************************************** reset password
     * *************************************************************
     */
    /*
     * *****************************************************************************************************************
     * *****************************
     */

    // TODO : add password verification
    /*
     * @Test public void testResetPasswordCode() throws VipException { configurationBusiness.resetPassword(emailUser1,
     * configurationBusiness.getUser(emailUser1).getCode(), "test new password"); }
     */

    @Test
    public void testCatchSendResetPasswordWrongCode() throws VipException {
        Exception exception = assertThrows(VipException.class,
                () -> passwordBusiness.reset(emailUser1, "test code", "test new password"));

        // Exception added before the beginning of the internship
        assertTrue(StringUtils.contains(exception.getMessage(), "Wrong reset code"));
    }

    /*
     * *****************************************************************************************************************
     * *****************************
     */
    /*
     * ****************************************************************** check roles
     * ***************************************************************
     */
    /*
     * *****************************************************************************************************************
     * *****************************
     */

    @Test
    public void testIsDeveloper() throws VipException {
        assertFalse(user3.isDeveloper());
        user3.setLevel(Developer);
        assertTrue(user3.isDeveloper());
    }

    @Test
    public void testIsGroupNotAdmin() throws VipException {
        assertFalse(user3.isGroupAdmin());
    }

    @Test
    public void testIsGroupAdmin() throws VipException {
        assertTrue(user4.isGroupAdmin());
    }

    @Test
    public void testAssAcceptedTermOfUses() throws VipException {
        assertTrue(user4.hasAcceptTermsOfUse());
    }

    /*
     * *****************************************************************************************************************
     * *****************************
     */
    /*
     * ******************************************************************** signout
     * *****************************************************************
     */
    /*
     * *****************************************************************************************************************
     * *****************************
     */

    @Test
    public void testSignout() throws VipException {
        assertNull(userBusiness.getUser(emailUser1).getSession());
        authenticationBusiness.signin(emailUser1, "testPassword");
        assertNotNull(userBusiness.getUser(emailUser1).getSession());
        authenticationBusiness.signout(emailUser1);
        // session has now a random value
        assertNotNull(userBusiness.getUser(emailUser1).getSession());
    }

    /*
     * *****************************************************************************************************************
     * *****************************
     */
    /*
     * ****************************************************************** activate account
     * ***************************************************************
     */
    /*
     * *****************************************************************************************************************
     * *****************************
     */

    @Test
    public void testCatchActivateIncorrectCode() {
        Exception exception = assertThrows(VipException.class,
                () -> authenticationBusiness.activate(emailUser1, "incorrect code"));

        // Exception added before the beginning of the internship
        assertTrue(StringUtils.contains(exception.getMessage(), "Activation failed."));

    }
    @Test
    public void testSignupThenSignin() throws VipException, GRIDAClientException {
        clearContext();
        User newUser = new User("firstName", "lastName", "email10@test.fr", "institution", CountryCode.fr);
        newUser.setPassword("password");
        authenticationBusiness.signup(newUser, "");

        assertNotNull(authenticationBusiness.signin("email10@test.fr", "password"));
        assertThrows(VipException.class, () -> authenticationBusiness.signin("email10@test.fr", "wrong password"));
    }

    @Test
    public void testResetPasswordThenSignin() throws VipException {
        String code = userBusiness.getUser(emailUser1).getCode();

        passwordBusiness.reset(emailUser1, code, "test new password");

        assertNotNull(authenticationBusiness.signin(emailUser1, "test new password"));
        assertThrows(VipException.class, () -> authenticationBusiness.signin(emailUser1, "testPassword"));
    }

    @Test
    public void testSigninRefusedWhenAccountLocked() {
        // the account is locked after more than 5 failed attempts
        for (int i = 0; i < 6; i++) {
            assertThrows(VipException.class, () -> authenticationBusiness.signin(emailUser3, "wrong password"));
        }
        // even the correct password is now refused
        assertThrows(VipException.class, () -> authenticationBusiness.signin(emailUser3, "testPassword"));
    }

}
