package com.movie.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.movie.entity.Movie;
import com.movie.vo.AdminMovieVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 电影表 Mapper
 */
@Mapper
public interface MovieMapper extends BaseMapper<Movie> {

    List<AdminMovieVO> pageAdminMovies(IPage<AdminMovieVO> page,
                                       @Param("name") String name,
                                       @Param("categoryId") Long categoryId,
                                       @Param("status") Integer status,
                                       @Param("expiredOnly") Boolean expiredOnly,
                                       @Param("minScore") BigDecimal minScore,
                                       @Param("releaseStartDate") LocalDate releaseStartDate,
                                       @Param("releaseEndDate") LocalDate releaseEndDate,
                                       @Param("sortBy") String sortBy,
                                       @Param("ascending") boolean ascending);

    AdminMovieVO selectAdminMovieById(@Param("movieId") Long movieId);

    /** 查询全部已过期电影（用于一键解绑与一键删除） */
    List<AdminMovieVO> listExpiredMovies();

    /** 一键解绑：逻辑清除电影的收藏/想看/评价及点赞关联 */
    int unbindFavorites(@Param("movieId") Long movieId);

    int unbindWishes(@Param("movieId") Long movieId);

    int unbindReviews(@Param("movieId") Long movieId);

    int unbindReviewLikes(@Param("movieId") Long movieId);

    Long countSchedules(@Param("movieId") Long movieId);

    Long countFavorites(@Param("movieId") Long movieId);

    Long countWishes(@Param("movieId") Long movieId);

    Long countReviews(@Param("movieId") Long movieId);

    Long countMoviesByCategory(@Param("categoryId") Long categoryId);
}
