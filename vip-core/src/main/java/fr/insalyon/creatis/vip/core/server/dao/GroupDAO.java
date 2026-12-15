package fr.insalyon.creatis.vip.core.server.dao;

import fr.insalyon.creatis.vip.core.models.Group;
import fr.insalyon.creatis.vip.core.models.GroupType;
import java.util.List;
import java.util.Set;

public interface GroupDAO {

    public void add(Group group) throws DAOException;

    public void remove(String groupName) throws DAOException;

    public void update(String name, Group group) throws DAOException;

    public List<Group> get() throws DAOException;

    public Group getByName(String groupName) throws DAOException;

    public List<Group> getByType(GroupType type) throws DAOException;

    public List<Group> getByApplication(String applicationName) throws DAOException;

    public Set<Group> getByRessource(String ressourceName) throws DAOException;
}
