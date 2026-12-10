package com.github.yeungluhyun.service.repositry;

import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.Repository;

@NoRepositoryBean
public interface BaseRepository<T,ID> extends Repository<T,ID> {

    ID save(T entity);

    /**
     * 按 id 查询未删除的实体（派生查询：{@code id = ?1 and deleted = false}）。
     */
    T findByIdAndDeletedFalse(ID id);

}
