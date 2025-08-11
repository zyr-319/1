package com.fitnexa.domain;

import org.json.JSONObject;

import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class DeviceUser extends BaseEntity {
    /**
     * 注册用户
     */
    public static final int USER_TYPE_REGISTER = 1;
    /**
     * google 用户
     */
    public static final int USER_TYPE_GOOGLE = 2;
    /**
     * apple 用户
     */
    public static final int USER_TYPE_APPLE = 3;

    public static final String UNIT_FT_IN = "ft&in";
    public static final String UNIT_CM = "cm";
    public static final String UNIT_KG = "kg";
    public static final String UNIT_LBS = "lbs";

    private String userPassword;
    private String email;
    private String code;
    private String userId3rd;
    private Integer userType;
    private String firstName;
    private String lastName;
    private String dateOfBirth; //出生日期 YYYY-MM-DD
    private String gender; //男:Male 女：Female
    private Integer heightFtCm; //ft 和 cm 时的值
    private Integer heightIn; //in 时的值
    private String heightUnit; //cm、ft&in
    private Integer weight;
    private String weightUnit; //kg、lbs

    public JSONObject getResponseJsonData() {
        JSONObject data = new JSONObject();
        data.put("id", super.getId());
        data.put("email", email);
        data.put("firstName", firstName);
        data.put("lastName", lastName);
        data.put("dateOfBirth", dateOfBirth);
        data.put("gender", gender);
        data.put("heightFtCm", heightFtCm);
        data.put("heightIn", heightIn);
        data.put("heightUnit", heightUnit);
        data.put("weight", weight);
        data.put("weightUnit", weightUnit);
        return data;
    }
}
