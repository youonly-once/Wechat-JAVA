package cn.shu.wechat.entity.subtype;

public interface ResourceMessageInterface {

    String getExt();

    public void downloadResource();
    String getFilePath();
    String getSlavePath();
    Long getFileSize();
    default void setFileSize(Long fileSize){

    }
    default String getFileMd5(){
        return null;
    }
    default void setFileMd5(String md5){

    }
    default String getMediaId(){
        return null;
    }
    default void setMediaId(String mediaId){
    }
}
