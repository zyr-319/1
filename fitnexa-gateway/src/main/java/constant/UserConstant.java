package com.fitnexa.constant;

import java.util.HashMap;
import java.util.Map;

public class UserConstant {
    /**
     * 用户已失效，需重新登录
     */
    public static final String TOKEN_ERROR = "YS-500100110";

    public static final String FORBID_ACCESS = "YS-500100116";

    public static final String AI_TOO_MANY_REQUEST = "YS-500100117";

    public static final String DEFAULT_TOO_MANY_REQUEST = "YS-500100118";

    public static final String API_TOO_MANY_REQUEST = "YS-500100119";

    /**
     * 强迫下线
     */
    public static final String FORCE_LOGIN_USER = "YS-500100105";

    public static final String LOGIN_KEY = "LOGIN_USER:";

    public static final Map<String, String> RESPONSE_MAP = new HashMap<String, String>();

    public static final String AUTHORIZE_TOKEN = "userToken";

    public static final String USED_COUNT = "usedCount";
    public static final String TOTAL_LIMIT = "totalLimit";
}
