package fr.insalyon.creatis.vip.core.server.dao;

import fr.insalyon.creatis.vip.core.models.TermsOfUse;
import java.sql.Timestamp;

public interface TermsUseDAO {

    public void add(TermsOfUse termsOfUse) throws DAOException;

    public Timestamp getLastUpdateTermsOfUse() throws DAOException;
}
