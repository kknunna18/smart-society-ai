package com.example.smartsocietyai.common.response;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import java.util.AbstractList;
import java.util.List;
@Data
public abstract  class AbstractResponse {
    private Object responseData;
    private List<ResponseMessage> responseMsg;
    private String status = "SUCCESS";

    @Setter
    @Getter
    public static class ResponseMessage {
        private String code;
        private String message;
    }
}
