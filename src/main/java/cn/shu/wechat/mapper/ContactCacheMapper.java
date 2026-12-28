package cn.shu.wechat.mapper;

import cn.shu.wechat.entity.Contacts;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 联系人本地缓存表 contact_cache 的 MyBatis 映射。
 * <p>
 * 群成员以 group_name 区分：group_name 为空表示联系人/群本身，等于群用户名表示该群的成员。
 *
 * @author 舒新胜
 */
public interface ContactCacheMapper extends BaseMapper<Contacts> {

    /**
     * 建表（幂等）
     */
    int createTableIfNotExists();

    /**
     * 批量写入同一 group_name 下的联系人，存在则覆盖
     *
     * @param account    所属登录账号
     * @param updateTime 更新时间文本
     * @param list       联系人列表
     * @return 影响行数
     */
    int insertOrReplaceList(@Param("account") String account,
                            @Param("updateTime") String updateTime,
                            @Param("list") List<Contacts> list);

    /**
     * 读取联系人/群本身（group_name 为空）
     *
     * @param account 登录账号
     * @return 联系人列表
     */
    List<Contacts> selectContacts(@Param("account") String account);

    /**
     * 读取全部群成员（group_name 非空）
     *
     * @param account 登录账号
     * @return 群成员列表，groupName 已回填
     */
    List<Contacts> selectMembers(@Param("account") String account);

    /**
     * 删除指定账号的全部缓存
     *
     * @param account 登录账号
     * @return 影响行数
     */
    int deleteByAccount(@Param("account") String account);
}