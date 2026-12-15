package fr.insalyon.creatis.vip.core.server.model;

import com.fasterxml.jackson.annotation.JsonView;
import fr.insalyon.creatis.vip.core.server.inter.DataViews;
import java.util.List;

@JsonView(DataViews.User.class)
public class PrecisePage<T> {

    public List<T> data;
    public int total;
}
