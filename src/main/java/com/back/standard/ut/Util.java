package com.back.standard.ut;

// 업무와 관계없는 범용 도구
public class Util {
    public static class reflection {
        // private 필드의 값을 강제로 바꾼다. setter 를 열지 않고 테스트용 데이터를 만들 때만 쓴다.
        public static void setField(Object obj, String fieldName, Object value) {
            try {
                var field = obj.getClass().getDeclaredField(fieldName);
                field.setAccessible(true);
                field.set(obj, value);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
    }
}
