package cn.shu.wechat.mapper;

import cn.shu.wechat.entity.Message;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * @作者 舒新胜
 * @项目 AutoWechat
 * @创建时间 8/7/2021 12:31
 */
public interface MessageMapper extends BaseMapper<Message> {

    int deleteByPrimaryKey(String id);

    int insertOrUpdate(Message record);

    int insertOrUpdateSelective(Message record);

    int insertSelective(Message record);

    Message selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(Message record);

    int updateByPrimaryKey(Message record);

    int updateBatch(List<Message> list);

    int batchInsert(@Param("list") List<Message> list);

    Message selectLastMessage( @Param("userName") String userName
            , @Param("remarkName") String remarkName
            , @Param("nickName") String nickName);

    /**
     * 按微信消息ID查询消息
     * <p>
     * Message 是抽象单表继承根类，不能用 MyBatis-Plus 的 selectList（按实体类反射实例化），
     * 必须走 XML 中带 discriminator 的 BaseResultMap 分发到具体子类。
     *
     * @param msgId 微信消息ID
     * @return 消息列表
     */
    List<Message> selectByMsgId(String msgId);

    List<Message> selectByPage(@Param("start") int start
            , @Param("end") int end
            , @Param("userName") String userName
            , @Param("remarkName") String remarkName
            , @Param("nickName") String nickName, @Param("type") Integer type);

    /**
     * 查询指定会话中早于指定时间的图片消息（msgType=3），按消息时间倒序。
     * <p>
     * 用于图片查看器从当前已加载的图片继续向前翻页，不受聊天面板消息条数限制。
     *
     * @param userName   会话 id
     * @param remarkName 会话备注名
     * @param nickName   会话昵称
     * @param beforeTime 时间上界（不含）
     * @param limit      本次最多返回条数
     * @return 图片消息列表，按消息时间倒序
     */
    List<Message> selectImageBefore(@Param("userName") String userName,
                                    @Param("remarkName") String remarkName,
                                    @Param("nickName") String nickName,
                                    @Param("beforeTime") LocalDateTime beforeTime,
                                    @Param("limit") int limit);

    List<Message> selectByPageAi(@Param("start") int start
            , @Param("end") int end
            , @Param("userName") String userName
            , @Param("remarkName") String remarkName
            , @Param("nickName") String nickName, @Param("type") Integer type);

    /**
     * 分页搜索文件
     * @param key 关键词
     * @param userName 限定会话的UserName（为空时不限会话）
     * @param remarkName 限定会话的备注名，与聊天记录查询一致，用于兼容历史数据
     * @param nickName 限定会话的昵称，与聊天记录查询一致，用于兼容历史数据
     * @param offset 偏移量
     * @param limit 每页数量
     * @return 消息列表
     */
    List<Message> searchFileByName(@Param("key") String key
            , @Param("userName") String userName
            , @Param("remarkName") String remarkName
            , @Param("nickName") String nickName
            , @Param("offset") int offset, @Param("limit") int limit);

    /**
     * 分页搜索消息内容
     * @param key 关键词
     * @param userName 限定会话的UserName（为空时不限会话）
     * @param remarkName 限定会话的备注名，与聊天记录查询一致，用于兼容历史数据
     * @param nickName 限定会话的昵称，与聊天记录查询一致，用于兼容历史数据
     * @param offset 偏移量
     * @param limit 每页数量
     * @return 消息列表
     */
    List<Message> searchMessageByKey(@Param("key") String key
            , @Param("userName") String userName
            , @Param("remarkName") String remarkName
            , @Param("nickName") String nickName
            , @Param("offset") int offset, @Param("limit") int limit);

    /**
     * 按多个可选参数查询消息
     * <p>
     * 条件以 Map 传入，key 不存在或 value 为 null/空串时自动忽略，便于后续扩充。
     * 支持的 key：
     * <ul>
     *   <li>filePath    — 精确匹配 file_path</li>
     *   <li>startTime   — message_time 下界（含，LocalDateTime）</li>
     *   <li>endTime     — message_time 上界（含，LocalDateTime）</li>
     * </ul>
     * 结果按 message_time 倒序；走 BaseResultMap + discriminator 多态映射。
     *
     * @param params 查询参数 Map
     * @return 消息列表
     */
    List<Message> selectByParams(@Param("params") Map<String, Object> params);
    List<Message> selectMediaIdByPath(@Param("params") Map<String, Object> params);

    /**
     * 查询群成员消息数量
     * @param fromUserName 群Username
     * @param fromNickName 群昵称
     * @param fromRemarkName 群备注
     * @return list
     */
    List<Map<String,Object>> selectGroupUserMessageCount(@Param("fromUserName") String fromUserName,
                                                   @Param("fromNickName") String fromNickName,
                                                   @Param("fromRemarkName") String fromRemarkName,
                                                   @Param("count") int count);

    /**
     * 查询用户发送消息数量
     * @param fromUserName Username
     * @param fromNickName 昵称
     * @param fromRemarkName 备注
     * @return list
     */
    List<Map<String,Object>> selectUserMessageCount(@Param("fromUserName") String fromUserName,
                                                   @Param("fromNickName") String fromNickName,
                                                   @Param("fromRemarkName") String fromRemarkName);

    /**
     * 按类型分组统计数据
     * @param fromUserName Username
     * @param fromNickName 昵称
     * @param fromRemarkName 备注
     * @return list
     */
    List<Map<String,Object>> groupByType(@Param("fromUserName") String fromUserName,
                                                    @Param("fromNickName") String fromNickName,
                                                    @Param("fromRemarkName") String fromRemarkName);

    /**
     * 按内容汇总统计数据
     * @param fromUserName Username
     * @param fromNickName 昵称
     * @param fromRemarkName 备注
     * @return list
     */
    List<Map<String,Object>> groupByContent(@Param("fromUserName") String fromUserName,
                                                    @Param("fromNickName") String fromNickName,
                                                    @Param("fromRemarkName") String fromRemarkName,
                                            @Param("n") Integer n);

}