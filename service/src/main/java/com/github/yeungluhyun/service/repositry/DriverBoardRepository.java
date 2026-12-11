package com.github.yeungluhyun.service.repositry;

import com.github.yeungluhyun.service.entity.DriverBoardEntity;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DriverBoardRepository extends BaseRepository<DriverBoardEntity,Integer>{

    @Query("""
    SELECT e FROM DriverBoardEntity e WHERE e.enable = true  ORDER BY e.id LIMIT 1
""")
    DriverBoardEntity findNow();



    DriverBoardEntity findByBoardName(@Param("boardName")String boardName);

}
