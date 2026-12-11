package com.github.yeungluhyun.service.repositry;

import com.github.yeungluhyun.service.entity.PiIoEntity;
import com.github.yeungluhyun.service.views.IoResultView;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PiIORepository extends BaseRepository<PiIoEntity, Integer>, JpaSpecificationExecutor<PiIoEntity> {

    /**
     * 一次查询返回 IO 及其 used 标记。
     * left join io_use_view：中间表存在该 io_id 即 used = true。
     *
     * @param driverBoard 驱动板标识，可为空
     */
    @Query("""
            select p.id as id, p.version as version, p.deleted as deleted,
                   p.address as address, p.feature as feature, p.description as description,
                   p.driverBoard as driverBoard,
                   case when u.ioId is not null then true else false end as used
            from PiIoEntity p
            left join IoUseView u on u.ioId = p.id
            where (:driverBoard is null or p.driverBoard = :driverBoard) 
            """)
    List<IoResultView> findAllWithUsed(@Param("driverBoard") String driverBoard);




}
