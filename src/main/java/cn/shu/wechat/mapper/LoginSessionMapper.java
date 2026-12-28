package cn.shu.wechat.mapper;

import cn.shu.wechat.entity.LoginSession;
import org.apache.ibatis.annotations.Param;

/**
 * 登录会话表 login_session 的 MyBatis 映射。
 * <p>
 * 会话表固定只保留一行，主键恒为 1。
 *
 * @author 舒新胜
 */
public interface LoginSessionMapper {

    /**
     * 建表（幂等）
     */
    int createTableIfNotExists();

    /**
     * 按主键读取会话
     *
     * @param id 固定为 1
     * @return 无记录时返回 null
     */
    LoginSession selectById(@Param("id") int id);

    /**
     * 写入整份会话，存在则覆盖
     *
     * @param id      固定为 1
     * @param session 会话数据
     * @return 影响行数
     */
    int insertOrReplace(@Param("id") int id, @Param("session") LoginSession session);

    /**
     * 更新会话状态
     *
     * @param id         固定为 1
     * @param status     会话状态
     * @param updateTime 更新时间（毫秒）
     * @return 影响行数
     */
    int updateStatus(@Param("id") int id,
                     @Param("status") String status,
                     @Param("updateTime") long updateTime);
}