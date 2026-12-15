package fr.insalyon.creatis.vip.social.client.view.message.group;

import com.google.gwt.user.client.rpc.AsyncCallback;
import com.smartgwt.client.types.Alignment;
import com.smartgwt.client.types.Cursor;
import com.smartgwt.client.types.VerticalAlignment;
import com.smartgwt.client.util.BooleanCallback;
import com.smartgwt.client.util.SC;
import com.smartgwt.client.widgets.Img;
import com.smartgwt.client.widgets.events.ClickEvent;
import com.smartgwt.client.widgets.events.ClickHandler;
import com.smartgwt.client.widgets.layout.HLayout;
import com.smartgwt.client.widgets.layout.VLayout;
import fr.insalyon.creatis.vip.core.client.CoreModule;
import fr.insalyon.creatis.vip.core.client.view.layout.Layout;
import fr.insalyon.creatis.vip.core.client.view.util.WidgetUtil;
import fr.insalyon.creatis.vip.social.client.SocialConstants;
import fr.insalyon.creatis.vip.social.client.rpc.SocialService;
import fr.insalyon.creatis.vip.social.client.rpc.SocialServiceAsync;
import fr.insalyon.creatis.vip.social.models.GroupMessage;

/**
 *
 * @author Rafael Ferreira da Silva
 */
public class GroupMessageBoxLayout extends HLayout {

    private GroupMessage message;

    public GroupMessageBoxLayout(GroupMessage message) {

        this.message = message;

        this.setMembersMargin(2);
        this.setWidth100();
        this.setHeight(50);
        this.setBackgroundColor("#FFFFFF");

        configureImageLayout();
        configureMainLayout();
        configureDateLayout();
        configureActionLayout();

    }

    /**
     * Configures the image layout.
     */
    private void configureImageLayout() {

        VLayout imgLayout = new VLayout();
        imgLayout.setPadding(2);
        imgLayout.setWidth(50);
        imgLayout.setHeight(50);
        imgLayout.setAlign(Alignment.CENTER);

        imgLayout.addMember(new Img(SocialConstants.ICON_USER, 48, 48));
        this.addMember(imgLayout);
    }

    /**
     * Configures the main layout of a message.
     */
    private void configureMainLayout() {

        VLayout mainLayout = new VLayout(2);
        mainLayout.setWidth("*");
        mainLayout.setHeight(50);
        mainLayout.setAlign(Alignment.CENTER);

        mainLayout.addMember(WidgetUtil
                .getLabel("<b>" + message.getSender().getFullName() + "</b>: " + message.getTitle(), 15, Cursor.HAND));

        String messageSummary = message.getMessage().substring(0, Math.min(50, message.getMessage().length()));
        mainLayout.addMember(
                WidgetUtil.getLabel("<font color=\"#666666\">" + messageSummary + "...</font>", 15, Cursor.HAND));

        mainLayout.addClickHandler(new ClickHandler() {

            @Override
            public void onClick(ClickEvent event) {
                setBackgroundColor("#FFFFFF");
                new GroupMessageViewerWindow(message).show();
            }
        });

        this.addMember(mainLayout);
    }

    /**
     * Configures message posted date.
     */
    private void configureDateLayout() {

        VLayout dateLayout = new VLayout(5);
        dateLayout.setHeight(50);
        dateLayout.setWidth(150);
        dateLayout.setAlign(VerticalAlignment.TOP);

        dateLayout.addMember(WidgetUtil.getLabel("<font color=\"#666666\">" + message.getPosted() + "</font>", 15));

        this.addMember(dateLayout);
    }

    /**
     * Configures actions related to a message.
     */
    private void configureActionLayout() {

        VLayout actionLayout = new VLayout(5);
        actionLayout.setHeight(50);
        actionLayout.setWidth(30);
        actionLayout.setAlign(VerticalAlignment.TOP);

        if (CoreModule.user.getEmail().equals(message.getSender().getEmail())) {
            Img removeImg = new Img(SocialConstants.ICON_REMOVE, 16, 16);
            removeImg.setCursor(Cursor.HAND);
            removeImg.setPrompt("Remove");
            removeImg.addClickHandler(new ClickHandler() {

                @Override
                public void onClick(ClickEvent event) {
                    remove();
                }
            });
            actionLayout.addMember(removeImg);
        }

        this.addMember(actionLayout);
    }

    private void remove() {

        SC.confirm("Do you really want to remove this message?", new BooleanCallback() {

            @Override
            public void execute(Boolean value) {

                if (value != null && value) {
                    SocialServiceAsync service = SocialService.Util.getInstance();
                    AsyncCallback<Void> callback = new AsyncCallback<Void>() {

                        @Override
                        public void onFailure(Throwable caught) {
                            Layout.getInstance()
                                    .setWarningMessage("Unable to remove message:<br />" + caught.getMessage());
                        }

                        @Override
                        public void onSuccess(Void result) {
                            destroy();
                        }
                    };
                    service.removeGroupMessage(message.getId(), callback);
                }
            }
        });
    }
}
