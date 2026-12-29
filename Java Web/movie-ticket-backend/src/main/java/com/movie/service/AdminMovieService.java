package com.movie.service;

import com.movie.common.PageResult;
import com.movie.dto.MovieCategorySaveDTO;
import com.movie.dto.MovieSaveDTO;
import com.movie.entity.Movie;
import com.movie.entity.MovieCategory;
import com.movie.query.MovieQuery;
import com.movie.vo.AdminMovieVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * 管理端电影与分类服务
 */
public interface AdminMovieService {

    PageResult<AdminMovieVO> pageMovies(MovieQuery query);

    List<MovieCategory> listCategories();

    Map<String, Object> getOptions();

    AdminMovieVO getDetail(Long id);

    AdminMovieVO createMovie(MovieSaveDTO dto);

    AdminMovieVO updateMovie(Long id, MovieSaveDTO dto);

    AdminMovieVO updateStatus(Long id, Integer status);

    AdminMovieVO updateHot(Long id, Integer hot);

    void deleteMovie(Long id);

    /** 一键删除所有可删除的已过期电影，返回删除数与因关联而被跳过的原因 */
    Map<String, Object> deleteExpiredMovies();

    /** 一键解绑指定电影的收藏/想看/评价与无订单排片，返回解绑明细与剩余锁定原因 */
    Map<String, Object> unbindMovie(Long id);

    /** 一键解绑所有已过期电影的安全关联 */
    Map<String, Object> unbindExpiredMovies();

    MovieCategory createCategory(MovieCategorySaveDTO dto);

    MovieCategory updateCategory(Long id, MovieCategorySaveDTO dto);

    void deleteCategory(Long id);

    String uploadPoster(MultipartFile file);

    /** 自动下映上映日期已过的电影并停售其未结束排片，返回关闭数量 */
    int closeExpiredMovies();
}
