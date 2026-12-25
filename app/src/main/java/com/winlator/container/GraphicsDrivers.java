package com.winlator.container;

import android.content.Context;

import com.winlator.core.ComponentCatalog;
import com.winlator.core.GPUHelper;
import com.winlator.core.KeyValueSet;

public abstract class GraphicsDrivers {
    public static final String TURNIP = "turnip";
    public static final String VORTEK = "vortek";
    public static final String ZINK = "zink";
    public static final String VIRGL = "virgl";
    public static final String GLADIO = "gladio";
    public static final String DEFAULT_VULKAN_DRIVER = VORTEK;
    public static final String DEFAULT_OPENGL_DRIVER = ZINK;

    public static String getName(String identifier) {
        switch (identifier) {
            case TURNIP: return "Turnip";
            case VORTEK: return "Vortek";
            case ZINK: return "Zink";
            case VIRGL: return "VirGL";
            case GLADIO: return "Gladio";
            default: return "None";
        }
    }

    public static boolean isVulkanDriver(String identifier) {
        return identifier != null && (identifier.equals(TURNIP) || identifier.equals(VORTEK));
    }

    public static boolean isOpenGLDriver(String identifier) {
        return identifier != null && (identifier.equals(ZINK) || identifier.equals(VIRGL) || identifier.equals(GLADIO));
    }

    public static String[] getItems(String apiName) {
        if (apiName.equalsIgnoreCase("VULKAN")) {
            return new String[]{getName(TURNIP), getName(VORTEK)};
        }
        else if (apiName.equalsIgnoreCase("OPENGL")) {
            return new String[]{getName(ZINK), getName(VIRGL), getName(GLADIO)};
        }
        else return new String[0];
    }

    /** 名字走清单（assets/component_catalog.json），清单缺项时回落到上面的硬编码名字。 */
    public static String getName(Context context, String identifier) {
        return ComponentCatalog.displayName(context, identifier, getName(identifier));
    }

    /** 列表顺序也走清单。清单读不到就回落到硬编码顺序，行为和以前一致。 */
    public static String[] getItems(Context context, String apiName) {
        String api = apiName.equalsIgnoreCase("VULKAN") ? "vulkan" : (apiName.equalsIgnoreCase("OPENGL") ? "opengl" : null);
        if (api != null) {
            String[] identifiers = ComponentCatalog.idsFor(context, api);
            if (identifiers.length > 0) {
                String[] names = new String[identifiers.length];
                for (int i = 0; i < identifiers.length; i++) names[i] = getName(context, identifiers[i]);
                return names;
            }
        }
        return getItems(apiName);
    }

    /** 说明文字，长按或点齿轮时用。清单里没有就返回 null。 */
    public static String getInfo(Context context, String identifier) {
        return ComponentCatalog.info(context, identifier);
    }

    public static String[] parseIdentifiers(String graphicsDriver) {
        if (graphicsDriver == null || graphicsDriver.isEmpty()) return new String[]{DEFAULT_VULKAN_DRIVER, DEFAULT_OPENGL_DRIVER};
        if (graphicsDriver.contains(",")) {
            return graphicsDriver.split(",");
        }
        else {
            if (isVulkanDriver(graphicsDriver)) {
                return new String[]{graphicsDriver, DEFAULT_OPENGL_DRIVER};
            }
            else if (isOpenGLDriver(graphicsDriver)) {
                return new String[]{DEFAULT_VULKAN_DRIVER, graphicsDriver};
            }
            else return new String[]{DEFAULT_VULKAN_DRIVER, DEFAULT_OPENGL_DRIVER};
        }
    }

    /**
     * Extracts the Vulkan half of a combined driver config string
     * ("vulkanConfig|openglConfig", the format GraphicsDriverPicker exposes).
     * A config without a separator is already the Vulkan half. Mirrors the
     * first segment of {@link #parseConfigs}, so a trailing "|" or an OpenGL
     * segment can never become part of the last key's value.
     */
    public static KeyValueSet getVulkanConfig(String graphicsDriverConfig) {
        if (graphicsDriverConfig == null) return new KeyValueSet();
        int separator = graphicsDriverConfig.indexOf("|");
        return new KeyValueSet(separator != -1 ? graphicsDriverConfig.substring(0, separator) : graphicsDriverConfig);
    }

    public static KeyValueSet[] parseConfigs(String graphicsDriver, String graphicsDriverConfig) {
        if (graphicsDriverConfig == null || graphicsDriverConfig.isEmpty()) return new KeyValueSet[]{new KeyValueSet(), new KeyValueSet()};
        int separator = graphicsDriverConfig.indexOf("|");
        if (separator != -1) {
            String first = graphicsDriverConfig.substring(0, separator);
            String second = graphicsDriverConfig.substring(separator + 1);
            return new KeyValueSet[]{new KeyValueSet(first), new KeyValueSet(second)};
        }
        else {
            if (isVulkanDriver(graphicsDriver)) {
                return new KeyValueSet[]{new KeyValueSet(graphicsDriverConfig), new KeyValueSet()};
            }
            else if (isOpenGLDriver(graphicsDriver)) {
                return new KeyValueSet[]{new KeyValueSet(), new KeyValueSet(graphicsDriverConfig)};
            }
            else return new KeyValueSet[]{new KeyValueSet(), new KeyValueSet()};
        }
    }

    public static String getDefaultDriver(Context context) {
        return GPUHelper.getAdrenoModelId(context) > 0 ? GraphicsDrivers.TURNIP+","+GraphicsDrivers.DEFAULT_OPENGL_DRIVER : GraphicsDrivers.VORTEK+","+GraphicsDrivers.DEFAULT_OPENGL_DRIVER;
    }
}
