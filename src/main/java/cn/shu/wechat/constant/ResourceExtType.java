package cn.shu.wechat.constant;

public enum ResourceExtType {
    IMAGE("IMAGE","IMAGE"),
    VIDEO("VIDEO", "VIDEO");


    private final String description;
    private final String code;

    ResourceExtType(String description, String code) {
        this.description = description;
        this.code = code;
    }

    public String getDescription() {
        return description;
    }

    public String getCode() {
        return code;
    }

    public static ResourceExtType fromCode(String code) {
        for (ResourceExtType type : values()) {
            if (type.getCode().equalsIgnoreCase(code)) {
                return type;
            }
        }
        return null;
    }
}
