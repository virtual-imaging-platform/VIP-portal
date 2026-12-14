package fr.insalyon.creatis.vip.gatelab.client.view.launch;

import com.smartgwt.client.widgets.IButton;
import com.smartgwt.client.widgets.events.ClickEvent;
import com.smartgwt.client.widgets.events.ClickHandler;
import com.smartgwt.client.widgets.tab.events.TabSelectedEvent;
import com.smartgwt.client.widgets.tab.events.TabSelectedHandler;
import fr.insalyon.creatis.vip.application.client.view.launch.LaunchFormLayout;
import fr.insalyon.creatis.vip.application.client.view.launch.LaunchTab;
import fr.insalyon.creatis.vip.application.models.boutiquesTools.BoutiquesApplication;
import fr.insalyon.creatis.vip.application.models.boutiquesTools.BoutiquesApplicationExtensions;
import fr.insalyon.creatis.vip.application.models.boutiquesTools.BoutiquesInput;
import fr.insalyon.creatis.vip.core.client.view.CoreConstants;
import fr.insalyon.creatis.vip.core.client.view.layout.Layout;
import fr.insalyon.creatis.vip.core.client.view.util.WidgetUtil;
import fr.insalyon.creatis.vip.datamanager.client.DataManagerConstants;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 *
 * @author Sorina Camarasu, Rafael Ferreira da Silva
 */
public class GateLabLaunchTab extends LaunchTab {

    private LoadMacWindow loadMacWindow;
    private String baseDir;
    private IButton loadMacButton;

    public static final String GATE_INPUT_ID = "gateInput";
    public static final String NB_JOBS_INPUT_ID = "numberOfJobs";
    public static final String MACFILE_INPUT_ID = "macfileName";

    private static GateLabLaunchTab activeInstance;
    public static GateLabLaunchTab findActive() {
        return activeInstance;
    }
    public GateLabLaunchTab(String applicationName, String applicationVersion, String applicationClass) {
        super(applicationName, applicationVersion, applicationClass);
        addTabSelectedHandler(new TabSelectedHandler() {
            @Override
            public void onTabSelected(TabSelectedEvent event) {
                activeInstance = GateLabLaunchTab.this;
            }
        });
    }

    public GateLabLaunchTab(String applicationName, String applicationVersion, String applicationClass,
            String simulationName, Map<String, String> inputs) {
        super(applicationName, applicationVersion, applicationClass, simulationName, inputs);
        addTabSelectedHandler(new TabSelectedHandler() {
            @Override
            public void onTabSelected(TabSelectedEvent event) {
                activeInstance = GateLabLaunchTab.this;
            }
        });
    }

    @Override
    protected void init() {
        super.init();
        baseDir = DataManagerConstants.ROOT + "/Home/myGateSimus/inputs";
        this.showExamples = false;
        this.showSeparators = false;

        if (this.inputs == null) {
            // if inputs is null, it is NOT a relaunch and only the launch mac button must be shown first
            initComplete();
            configureLoadMacButton();
        }
    }

    private void configureLoadMacButton() {

        loadMacButton = WidgetUtil.getIButton("Load Main MacFile", CoreConstants.ICON_SAVED, new ClickHandler() {
            @Override
            public void onClick(ClickEvent event) {
                if (launchFormLayout.getSimulationName() != null) {
                    loadMacWindow = new LoadMacWindow(modal, baseDir);
                    loadMacWindow.show();
                } else {
                    Layout.getInstance().setWarningMessage("Please first fill in execution name.");
                }
            }
        });
        loadMacButton.setWidth(150);
    }

    @Override
    protected void addExtensionAndCreateForm(BoutiquesApplication applicationTool, Boolean addResultsDirectoryInput,
            Runnable launchFormCreator) {
        verifyBoutiquesDescriptor(applicationTool);
        BoutiquesApplicationExtensions extensions = new BoutiquesApplicationExtensions(true);
        applicationTool.setBoutiquesExtensions(extensions);

        extensions.addNonListInputs(GATE_INPUT_ID, NB_JOBS_INPUT_ID, MACFILE_INPUT_ID);
        enrichNumberOfJobsInput(applicationTool, extensions);
        launchFormCreator.run();
    }

    private void verifyBoutiquesDescriptor(BoutiquesApplication applicationTool) {
        verifyBoutiquesInput(applicationTool, GATE_INPUT_ID, BoutiquesInput.InputType.FILE);
        verifyBoutiquesInput(applicationTool, NB_JOBS_INPUT_ID, BoutiquesInput.InputType.NUMBER);
        verifyBoutiquesInput(applicationTool, MACFILE_INPUT_ID, BoutiquesInput.InputType.STRING);
    }

    private void verifyBoutiquesInput(BoutiquesApplication applicationTool, String inputId,
            BoutiquesInput.InputType type) {
        Optional<BoutiquesInput> boutiquesInput = applicationTool.getInputs().stream()
                .filter(input -> inputId.equals(input.getId())).findAny();
        LaunchFormLayout.assertCondition(boutiquesInput.isPresent(),
                "Missing {" + inputId + "} input in Gate descriptor");
        LaunchFormLayout.assertCondition(type.equals(boutiquesInput.get().getType()),
                "Input {" + inputId + "} must have a number type in Gate descriptor");
    }

    private void enrichNumberOfJobsInput(BoutiquesApplication applicationTool,
            BoutiquesApplicationExtensions extensions) {
        BoutiquesInput numberOfJobs = applicationTool.getInputs().stream()
                .filter(input -> NB_JOBS_INPUT_ID.equals(input.getId())).findAny()
                .orElseThrow(IllegalStateException::new);
        Map<String, String> map = new LinkedHashMap<String, String>();
        map.put("1", "Short simulation of few minutes");
        map.put("10", "Simulation of few hours");
        map.put("100", "Simulation of a few days");
        map.put("500", "Simulation of more than a few days");
        LaunchFormLayout.assertCondition(
                numberOfJobs.getPossibleValues() != null && numberOfJobs.getPossibleValues().equals(map.keySet()),
                "Number of jobs in Gate descriptor does not have the expected values");
        extensions.addValueChoiceLabels(NB_JOBS_INPUT_ID, map);
    }

    @Override
    protected void onLaunchFormCreated() {
        if (this.inputs == null) {
            // on init, hide all inputs and launch buttons to put only the "load mac buttons"
            // only if inputs is null, otherwise it is a relaunch
            launchFormLayout.hideInputs();
            launchFormLayout.disableErrorsAndWarnings();
            launchFormLayout.setButtons(5, loadMacButton);
        }
    }

    @Override
    protected void onLaunchFormReady() {
        super.onLaunchFormReady();
        if ((simulationName != null) && (this.inputs != null)) {
            customizeGateForm();
        }
    }

    // Bug #2368
    private native void initComplete() /*-{
     $wnd.uploadMacComplete = function (inputList) {
           @fr.insalyon.creatis.vip.gatelab.client.view.launch.MacUploadBridge::notifyUploadComplete(Ljava/lang/String;)(inputList);
     };
     $wnd.close = function () {
     uploadMac.@fr.insalyon.creatis.vip.gatelab.client.view.launch.GateLabLaunchTab::close()();
     };
     }-*/;

    // Bug #2368
    public void uploadMacComplete(String inputList) {

        if (loadMacWindow != null) {
            loadMacWindow.destroy();
            loadMacWindow = null;

            modal.hide();
            // we get something like "gateInput = " + fileName + ", macfileName = " + mainMacFileName;
            String[] inputs = inputList.split(", ");
            Map<String, String> valuesMap = new HashMap<>();

            // first is a special case, we need to edit the path
            String[] it = inputs[0].split(" = ");
            valuesMap.put(it[0], baseDir.concat("/").concat(it[1]));

            String[] keyAndValue = inputs[1].split(" = ");
            valuesMap.put(keyAndValue[0], keyAndValue[1]);

            super.createButtons(); // override "load mac button" with "launch button"
            launchFormLayout.showInputs();
            launchFormLayout.enableErrorsAndWarnings();
            if (launchFormLayout.getSimulationName() != null) {
                launchFormLayout.loadInputs(launchFormLayout.getSimulationName(), valuesMap, false);
                customizeGateForm();
            } else {
                Layout.getInstance().setWarningMessage("Missing execution name. Please fill it in and start over.");
            }
        }
    }

    public void customizeGateForm() {
        // hide and disable some inputs
        launchFormLayout.makeInputUnmodifiable(GATE_INPUT_ID);
    }

    // called from JS
    public void close() {
        if (loadMacWindow != null) {
            loadMacWindow.destroy();
            loadMacWindow = null;

            modal.hide();
        }
    }
}
