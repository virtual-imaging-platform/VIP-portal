package fr.insalyon.creatis.vip.application.server.business;

import fr.insalyon.creatis.vip.application.models.Application;
import fr.insalyon.creatis.vip.application.server.dao.ApplicationDAO;
import fr.insalyon.creatis.vip.core.client.DefaultError;
import fr.insalyon.creatis.vip.core.client.VipException;
import fr.insalyon.creatis.vip.core.models.Group;
import fr.insalyon.creatis.vip.core.models.GroupType;
import fr.insalyon.creatis.vip.core.models.User;
import fr.insalyon.creatis.vip.core.server.business.GroupBusiness;
import fr.insalyon.creatis.vip.core.server.business.PageBuilder;
import fr.insalyon.creatis.vip.core.server.business.base.CommonBusiness;
import fr.insalyon.creatis.vip.core.server.dao.DAOException;
import fr.insalyon.creatis.vip.core.server.inter.annotations.VIPExternalSafe;
import fr.insalyon.creatis.vip.core.server.model.PrecisePage;
import java.util.*;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ApplicationBusiness extends CommonBusiness {

    private final Logger logger = LoggerFactory.getLogger(getClass());

    private ApplicationDAO applicationDAO;
    private GroupBusiness groupBusiness;
    private PageBuilder pageBuilder;

    @Autowired
    public ApplicationBusiness(ApplicationDAO applicationDAO, GroupBusiness groupBusiness, PageBuilder pageBuilder) {
        this.applicationDAO = applicationDAO;
        this.groupBusiness = groupBusiness;
        this.pageBuilder = pageBuilder;
    }

    @VIPExternalSafe
    public void add(Application app) throws VipException {
        // must have name and groups
        assertStringInputNotNullNotBlank(app.getName(), "name", "Must be present at creation");
        assertInputIsValid(app.getGroups() != null, "groups", "Must be present at creation");
        permissions.filter((chain) -> chain.admin().developer(() -> {
            // developers can only assign from private groups they belong to
            // at application creation
            permissions.checkOnlyUserPrivateGroups(app.getGroups());
            // dev cannot set the owner to someone else
            if (app.getOwner() != null && !app.getOwner().equals(getUserEmail())) {
                logger.error("{} cannot set application owner to {}", getUserEmail(), app.getOwner());
                throw new VipException(DefaultError.BAD_INPUT_FIELD, "owner", "Cannot set someone else");
            }
        }));
        if (app.getOwner() == null) {
            app.setOwner(getUserEmail());
        }
        try {
            applicationDAO.add(app);

            for (String groupName : app.getGroupsNames()) {
                associate(app, groupName);
            }
        } catch (DAOException ex) {
            throw new VipException(ex);
        }
    }

    @VIPExternalSafe
    public void remove(String name) throws VipException {
        Application app = get(name);
        if (app == null)
            return;

        permissions.filter((chain) -> chain.admin().developer(() -> {
            // this is related to developers
            // they can only remove application from private groups they belong to
            permissions.checkItemInList(app, getUserContextApplications());
            permissions.checkOnlyUserPrivateGroups(app.getGroups());
        }));
        try {
            logger.trace("Removing application: {}", name);
            applicationDAO.remove(name);
        } catch (DAOException ex) {
            throw new VipException(ex);
        }
    }

    @VIPExternalSafe
    public void update(Application app) throws VipException {
        // must have name and owner and groups
        assertStringInputNotNullNotBlank(app.getName(), "name", "Must be present at update");
        assertStringInputNotNullNotBlank(app.getOwner(), "owner", "Must be present at update");
        assertInputIsValid(app.getGroups() != null, "groups", "Must be present at update");
        Application existingApp = permissions.shouldExist(get(app.getName()), Application.class, app.getName());

        permissions.filter((chain) -> chain.admin().developer(() -> {
            // developer can only associate group at CREATION
            permissions.checkUnchanged(app.getGroups(), existingApp.getGroups());
            // edition only on application from privates groups
            permissions.checkOnlyUserPrivateGroups(existingApp.getGroups());
            // dev cannot change the owner
            if (!app.getOwner().equals(existingApp.getOwner())) {
                logger.error("{} cannot change application owner from {} to {}", getUserEmail(), existingApp.getOwner(),
                        app.getOwner());
                throw new VipException(DefaultError.BAD_INPUT_FIELD, "owner", "Cannot be changed by developper");
            }
        }));
        try {
            Set<String> beforeGroupsNames = existingApp.getGroupsNames();

            applicationDAO.update(app);
            for (String group : app.getGroupsNames()) {
                if (!beforeGroupsNames.removeIf((s) -> s.equals(group))) {
                    associate(app, group);
                }
            }
            for (String group : beforeGroupsNames) {
                dissociate(app, group);
            }
        } catch (DAOException ex) {
            throw new VipException(ex);
        }
    }

    @VIPExternalSafe
    public Application get(String name) throws VipException {
        List<Application> apps = getUserContextApplications();

        return apps.stream().filter((app) -> name.equals(app.getName())).findFirst().orElse(null);
    }

    @VIPExternalSafe
    public PrecisePage<Application> get(int offset, int quantity, String group) throws VipException {
        List<Application> apps;

        // permissions
        apps = getUserContextApplications();

        // filter
        if (group != null) {
            apps = apps.stream().filter((app) -> app.getGroupsNames().contains(group)).toList();
        }

        // pagination
        return pageBuilder.doPrecise(offset, quantity, apps);
    }

    @VIPExternalSafe
    public List<Application> getUserContextApplications() throws VipException {
        User user = getUser();

        if (user.isSystemAdministrator()) {
            return getApplications();
        } else {
            return getApplications(user);
        }
    }

    public Application getApplication(String applicationName) throws VipException {
        try {
            return mapGroups(applicationDAO.getApplication(applicationName));
        } catch (DAOException ex) {
            throw new VipException(ex);
        }
    }

    public List<Application> getApplications() throws VipException {
        try {
            return mapGroups(applicationDAO.getApplications());
        } catch (DAOException ex) {
            throw new VipException(ex);
        }
    }

    @VIPExternalSafe
    public List<Application> getApplications(User user) throws VipException {
        // this perform permissions filtering based on user group's membership
        // if you perform this function as an Admin you will only get
        // applications of groups you belong to.
        // notes: use getApplications() to retrieve everything in DB
        List<Group> userGroups = groupBusiness.getOrLoadUserGroups(user).stream()
                .filter((g) -> g.getType().equals(GroupType.APPLICATION)).collect(Collectors.toList());
        List<Application> result = new ArrayList<>();
        Set<String> appNames = new HashSet<>();

        // TODO : improve that, make that more efficient
        for (Group group : userGroups) {
            for (Application app : getApplications(group)) {
                if (appNames.add(app.getName())) {
                    result.add(app);
                }
            }
        }
        return result;
    }

    public List<Application> getApplications(Group group) throws VipException {
        try {
            return mapGroups(applicationDAO.getApplicationsByGroups(Set.of(group)));
        } catch (DAOException ex) {
            throw new VipException(ex);
        }
    }

    public List<Application> getApplicationsWithOwner(String email) throws VipException {
        try {
            return mapGroups(applicationDAO.getApplicationsWithOwner(email));
        } catch (DAOException ex) {
            throw new VipException(ex);
        }
    }

    public List<String> getApplicationNames() throws VipException {
        List<String> applicationNames = new ArrayList<String>();
        for (Application application : getApplications()) {
            applicationNames.add(application.getName());
        }
        return applicationNames;
    }

    public String getCitation(String name) throws VipException {
        try {
            return applicationDAO.getCitation(name);
        } catch (DAOException ex) {
            throw new VipException(ex);
        }
    }

    public void associate(Application app, String groupName) throws VipException {
        app = getApplication(app.getName());
        Group group = groupBusiness.get(groupName);
        if (group == null) {
            throw new VipException(DefaultError.NOT_FOUND, Group.class.getSimpleName(), groupName);
        }

        try {
            applicationDAO.associate(app, group);
        } catch (DAOException e) {
            throw new VipException(e);
        }
    }

    public void dissociate(Application app, String groupName) throws VipException {
        Group group = groupBusiness.get(groupName);
        if (group == null) {
            throw new VipException(DefaultError.NOT_FOUND, Group.class.getSimpleName(), groupName);
        }

        try {
            applicationDAO.dissociate(app, group);
        } catch (DAOException e) {
            throw new VipException(e);
        }
    }

    // this function need to only map groups that user can see
    // otherwise it will lead to permission leak issues
    private Application mapGroups(Application app) throws VipException {
        Set<Group> appGroups;

        if (app == null) {
            return null;
        } else {
            appGroups = new HashSet<Group>(groupBusiness.getByApplication(app.getName()));

            app.setGroups(permissions.filterOnlyUserGroups(appGroups));
            return app;
        }
    }

    private List<Application> mapGroups(List<Application> apps) throws VipException {
        for (Application app : apps) {
            mapGroups(app);
        }
        return apps;
    }
}
