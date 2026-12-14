package fr.insalyon.creatis.vip.application.client.inter;

import fr.insalyon.creatis.vip.application.models.Tag;
import java.util.List;

public interface CustomApplicationModule {

    public boolean doOverride(List<Tag> tags);
    public void run(String appName, String appVersion, String tileName);
}
