package com.fitnexa.constant;

public enum DeployTypeEnum {

    LOCAL("local-gateway-routes.json");

    private final String routeFile;

    DeployTypeEnum(String routeFile) {
        this.routeFile = routeFile;
    }

    public String getRouteFile() {
        return this.routeFile;
    }
}
