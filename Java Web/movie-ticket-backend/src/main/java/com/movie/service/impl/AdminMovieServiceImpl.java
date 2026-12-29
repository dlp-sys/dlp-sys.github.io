package com.movie.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.movie.common.PageResult;
import com.movie.dto.MovieCategorySaveDTO;
import com.movie.dto.MovieSaveDTO;
import com.movie.entity.Movie;
import com.movie.entity.MovieCategory;
import com.movie.entity.Schedule;
import com.movie.enums.ResultCode;
import com.movie.exception.BusinessException;
import com.movie.mapper.MovieCategoryMapper;
import com.movie.mapper.MovieMapper;
import com.movie.mapper.ScheduleMapper;
import com.movie.mapper.ScheduleSeatMapper;
import com.movie.query.MovieQuery;
import com.movie.service.AdminMovieService;
import com.movie.vo.AdminMovieVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 管理端电影与分类服务实现
 * 删除保护：存在未删除的排片/收藏/想看/评价时拒绝逻辑删除电影；
 * 分类被电影引用时拒绝删除分类。
 */
@Service
@RequiredArgsConstructor
public class AdminMovieServiceImpl implements AdminMovieService {

    private static final long MAX_POSTER_BYTES = 5L * 1024 * 1024;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");

    private final MovieMapper movieMapper;
    private final MovieCategoryMapper movieCategoryMapper;
    private final ScheduleMapper scheduleMapper;
    private final ScheduleSeatMapper scheduleSeatMapper;

    @Value("${app.upload-dir:./uploads}")
    private String uploadDir;

    @Override
    public PageResult<AdminMovieVO> pageMovies(MovieQuery query) {
        if (query.getReleaseStartDate() != null && query.getReleaseEndDate() != null
                && query.getReleaseStartDate().isAfter(query.getReleaseEndDate())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "上映开始日期不能晚于结束日期");
        }
        // 排序字段白名单，避免 SQL 注入
        String sortBy = query.getSortBy();
        if (sortBy != null && !Set.of("name", "score", "releaseDate", "createTime").contains(sortBy)) {
            sortBy = "hot";
        }
        IPage<AdminMovieVO> page = new Page<>(query.getPageNum(), query.getPageSize());
        List<AdminMovieVO> rows = movieMapper.pageAdminMovies(
                page, query.getName(), query.getCategoryId(), query.getStatus(), query.getExpiredOnly(),
                query.getMinScore(), query.getReleaseStartDate(), query.getReleaseEndDate(), sortBy, query.isAscending());
        rows.forEach(this::fillDerived);
        return PageResult.of(rows, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public List<MovieCategory> listCategories() {
        List<MovieCategory> categories = movieCategoryMapper.selectList(
                Wrappers.<MovieCategory>lambdaQuery()
                        .orderByAsc(MovieCategory::getSort)
                        .orderByAsc(MovieCategory::getId));
        categories.forEach(this::fillCategoryDerived);
        return categories;
    }

    @Override
    public Map<String, Object> getOptions() {
        List<Movie> movies = movieMapper.selectList(Wrappers.<Movie>lambdaQuery()
                .eq(Movie::getStatus, 1)
                .orderByDesc(Movie::getHot)
                .orderByDesc(Movie::getScore)
                .orderByAsc(Movie::getId));
        return Map.of("movies", movies, "categories", listCategories());
    }

    @Override
    public AdminMovieVO getDetail(Long id) {
        return getDetailOrThrow(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminMovieVO createMovie(MovieSaveDTO dto) {
        validateCategory(dto.getCategoryId(), true);
        Movie movie = new Movie();
        applySaveDTO(movie, dto);
        movie.setScore(dto.getScore() == null ? BigDecimal.ZERO : dto.getScore());
        movie.setHot(dto.getHot() == null ? 0 : dto.getHot());
        movieMapper.insert(movie);
        if (isReleaseDateExpired(dto.getReleaseDate())) {
            scheduleMapper.stopSellingByMovie(movie.getId());
        }
        return getDetailOrThrow(movie.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminMovieVO updateMovie(Long id, MovieSaveDTO dto) {
        Movie existing = requireMovie(id);
        validateCategory(dto.getCategoryId(), !dto.getCategoryId().equals(existing.getCategoryId()));
        Movie update = new Movie();
        update.setId(id);
        applySaveDTO(update, dto);
        movieMapper.updateById(update);
        if (isReleaseDateExpired(dto.getReleaseDate())) {
            scheduleMapper.stopSellingByMovie(id);
        }
        return getDetailOrThrow(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminMovieVO updateStatus(Long id, Integer status) {
        Movie existing = requireMovie(id);
        if (status == null || status < 0 || status > 2) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "上映状态不合法（0-待上映，1-热映中，2-已下映）");
        }
        if (status != 2 && isReleaseDateExpired(existing.getReleaseDate())) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    "上映日期 " + existing.getReleaseDate() + " 已过，无法上架，请先修改上映日期");
        }
        Movie update = new Movie();
        update.setId(id);
        update.setStatus(status);
        movieMapper.updateById(update);
        return getDetailOrThrow(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminMovieVO updateHot(Long id, Integer hot) {
        requireMovie(id);
        if (!Integer.valueOf(0).equals(hot) && !Integer.valueOf(1).equals(hot)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "热门标记不合法（0-否，1-是）");
        }
        Movie update = new Movie();
        update.setId(id);
        update.setHot(hot);
        movieMapper.updateById(update);
        return getDetailOrThrow(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteMovie(Long id) {
        AdminMovieVO detail = getDetailOrThrow(id);
        fillDeletable(detail);
        if (Boolean.FALSE.equals(detail.getDeletable())) {
            throw new BusinessException(ResultCode.CONFLICT, detail.getDeleteLockReason());
        }
        movieMapper.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> deleteExpiredMovies() {
        List<AdminMovieVO> expired = movieMapper.listExpiredMovies();
        List<Map<String, Object>> deleted = new ArrayList<>();
        List<Map<String, Object>> skipped = new ArrayList<>();
        for (AdminMovieVO vo : expired) {
            fillDerived(vo);
            if (Boolean.TRUE.equals(vo.getDeletable())) {
                movieMapper.deleteById(vo.getId());
                deleted.add(Map.of("id", vo.getId(), "name", vo.getName()));
            } else {
                skipped.add(Map.of("id", vo.getId(), "name", vo.getName(),
                        "reason", vo.getDeleteLockReason() == null ? "存在关联引用" : vo.getDeleteLockReason()));
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", expired.size());
        result.put("deletedCount", deleted.size());
        result.put("skippedCount", skipped.size());
        result.put("deleted", deleted);
        result.put("skipped", skipped);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> unbindMovie(Long id) {
        requireMovie(id);
        return doUnbind(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> unbindExpiredMovies() {
        List<AdminMovieVO> expired = movieMapper.listExpiredMovies();
        int favorites = 0, wishes = 0, reviews = 0, reviewLikes = 0, schedules = 0;
        List<Map<String, Object>> locked = new ArrayList<>();
        int deletableCount = 0;
        for (AdminMovieVO vo : expired) {
            Map<String, Object> one = doUnbind(vo.getId());
            favorites += (Integer) one.get("unboundFavorites");
            wishes += (Integer) one.get("unboundWishes");
            reviews += (Integer) one.get("unboundReviews");
            reviewLikes += (Integer) one.get("unboundReviewLikes");
            schedules += (Integer) one.get("unboundSchedules");
            if (Boolean.TRUE.equals(one.get("deletable"))) {
                deletableCount++;
            } else {
                locked.add(Map.of("id", vo.getId(), "name", vo.getName(),
                        "reason", one.get("deleteLockReason") == null ? "存在关联引用" : one.get("deleteLockReason")));
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("movieCount", expired.size());
        result.put("unboundFavorites", favorites);
        result.put("unboundWishes", wishes);
        result.put("unboundReviews", reviews);
        result.put("unboundReviewLikes", reviewLikes);
        result.put("unboundSchedules", schedules);
        result.put("deletableCount", deletableCount);
        result.put("lockedCount", locked.size());
        result.put("locked", locked);
        return result;
    }

    /** 安全解绑：仅逻辑清除收藏/想看/评价与无订单排片，保留全部财务记录 */
    private Map<String, Object> doUnbind(Long movieId) {
        int fav = nvlInt(movieMapper.unbindFavorites(movieId));
        int wish = nvlInt(movieMapper.unbindWishes(movieId));
        int reviewLikes = nvlInt(movieMapper.unbindReviewLikes(movieId));
        int review = nvlInt(movieMapper.unbindReviews(movieId));
        int schedules = unbindSafeSchedules(movieId);
        AdminMovieVO after = getDetailOrThrow(movieId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("movieId", movieId);
        result.put("movieName", after.getName());
        result.put("unboundFavorites", fav);
        result.put("unboundWishes", wish);
        result.put("unboundReviews", review);
        result.put("unboundReviewLikes", reviewLikes);
        result.put("unboundSchedules", schedules);
        result.put("deletable", after.getDeletable());
        result.put("deleteLockReason", after.getDeleteLockReason());
        return result;
    }

    /** 与排片删除保护口径一致：无未取消订单、无占用座位时才允许解绑排片 */
    private int unbindSafeSchedules(Long movieId) {
        List<Schedule> schedules = scheduleMapper.selectList(
                Wrappers.<Schedule>lambdaQuery().eq(Schedule::getMovieId, movieId));
        int count = 0;
        for (Schedule schedule : schedules) {
            long orders = nvl(scheduleMapper.countRelevantOrders(schedule.getId()));
            long occupied = nvl(scheduleMapper.countOccupiedSeats(schedule.getId()));
            if (orders > 0 || occupied > 0) {
                continue;
            }
            scheduleSeatMapper.deleteByScheduleId(schedule.getId());
            scheduleMapper.deleteById(schedule.getId());
            count++;
        }
        return count;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MovieCategory createCategory(MovieCategorySaveDTO dto) {
        checkCategoryName(dto.getName(), null);
        MovieCategory category = new MovieCategory();
        applyCategory(category, dto);
        movieCategoryMapper.insert(category);
        fillCategoryDerived(category);
        return category;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MovieCategory updateCategory(Long id, MovieCategorySaveDTO dto) {
        MovieCategory existing = movieCategoryMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "电影分类不存在");
        }
        checkCategoryName(dto.getName(), id);
        MovieCategory update = new MovieCategory();
        update.setId(id);
        applyCategory(update, dto);
        movieCategoryMapper.updateById(update);
        MovieCategory saved = movieCategoryMapper.selectById(id);
        fillCategoryDerived(saved);
        return saved;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteCategory(Long id) {
        MovieCategory existing = movieCategoryMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "电影分类不存在");
        }
        long count = nvl(movieMapper.countMoviesByCategory(id));
        if (count > 0) {
            throw new BusinessException(ResultCode.CONFLICT,
                    "该分类下仍有 " + count + " 部电影，请先调整电影分类再删除");
        }
        movieCategoryMapper.physicalDeleteById(id);
    }

    @Override
    public String uploadPoster(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "请选择要上传的海报图片");
        }
        if (file.getSize() > MAX_POSTER_BYTES) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "海报图片不能超过 5MB");
        }
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        int dot = original.lastIndexOf('.');
        String ext = dot >= 0 ? original.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "仅支持 jpg、jpeg、png、webp 格式的图片");
        }
        String filename = "poster_" + UUID.randomUUID().toString().replace("-", "") + "." + ext;
        try {
            Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            Path dest = dir.resolve(filename).normalize();
            if (!dest.startsWith(dir)) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "上传路径不合法");
            }
            file.transferTo(dest.toFile());
        } catch (IOException e) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "海报上传失败，请稍后重试");
        }
        return "/upload/" + filename;
    }

    private Movie requireMovie(Long id) {
        Movie movie = movieMapper.selectById(id);
        if (movie == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "电影不存在");
        }
        return movie;
    }

    private AdminMovieVO getDetailOrThrow(Long id) {
        AdminMovieVO vo = movieMapper.selectAdminMovieById(id);
        if (vo == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "电影不存在");
        }
        fillDerived(vo);
        return vo;
    }

    private void validateCategory(Long categoryId, boolean requireEnabled) {
        MovieCategory category = movieCategoryMapper.selectById(categoryId);
        if (category == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "电影分类不存在");
        }
        if (requireEnabled && !Integer.valueOf(1).equals(category.getStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "所选电影分类已禁用");
        }
    }

    private void checkCategoryName(String name, Long excludeId) {
        Long count = movieCategoryMapper.selectCount(
                Wrappers.<MovieCategory>lambdaQuery()
                        .eq(MovieCategory::getName, name)
                        .ne(excludeId != null, MovieCategory::getId, excludeId));
        if (count != null && count > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "分类名称已存在");
        }
    }

    private void applySaveDTO(Movie movie, MovieSaveDTO dto) {
        movie.setName(dto.getName());
        movie.setOriginalName(dto.getOriginalName());
        movie.setCategoryId(dto.getCategoryId());
        movie.setDirector(dto.getDirector());
        movie.setActors(dto.getActors());
        movie.setDuration(dto.getDuration());
        movie.setLanguage(StringUtils.hasText(dto.getLanguage()) ? dto.getLanguage() : "普通话");
        movie.setRegion(dto.getRegion());
        movie.setReleaseDate(dto.getReleaseDate());
        movie.setPosterUrl(dto.getPosterUrl());
        movie.setDescription(dto.getDescription());
        movie.setScore(dto.getScore());
        // 上映日期早于当前日期时自动关闭（下映），不依赖前端传入的上映状态
        movie.setStatus(isReleaseDateExpired(dto.getReleaseDate()) ? 2 : dto.getStatus());
        if (dto.getHot() != null) movie.setHot(dto.getHot());
    }

    private boolean isReleaseDateExpired(LocalDate releaseDate) {
        return releaseDate != null && releaseDate.isBefore(LocalDate.now());
    }

    private void fillCategoryDerived(MovieCategory category) {
        long count = nvl(movieMapper.countMoviesByCategory(category.getId()));
        category.setMovieCount(count);
        category.setDeleteLockReason(count > 0
                ? "该分类下仍有 " + count + " 部电影，禁止删除" : null);
    }

    private void applyCategory(MovieCategory category, MovieCategorySaveDTO dto) {
        category.setName(dto.getName());
        category.setSort(dto.getSort() == null ? 0 : dto.getSort());
        category.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
    }

    private void fillDerived(AdminMovieVO vo) {
        fillExpired(vo);
        fillDeletable(vo);
    }

    /** 已过期口径：status=2（已下映）或没有未结束（end_time > NOW()）的排片场次 */
    private void fillExpired(AdminMovieVO vo) {
        boolean down = Integer.valueOf(2).equals(vo.getStatus());
        boolean expired = down || nvl(vo.getFutureScheduleCount()) == 0;
        vo.setExpired(expired);
        if (!expired) {
            vo.setExpireReason(null);
        } else if (down && nvl(vo.getScheduleCount()) == 0) {
            vo.setExpireReason("已下映且无排片");
        } else if (down) {
            vo.setExpireReason("已下映且无未结束排片");
        } else {
            vo.setExpireReason("无未结束排片场次");
        }
    }

    private void fillDeletable(AdminMovieVO vo) {
        long schedules = nvl(vo.getScheduleCount());
        long favorites = nvl(vo.getFavoriteCount());
        long wishes = nvl(vo.getWishCount());
        long reviews = nvl(vo.getReviewCount());
        boolean deletable = schedules == 0 && favorites == 0 && wishes == 0 && reviews == 0;
        vo.setDeletable(deletable);
        if (deletable) {
            vo.setDeleteLockReason(null);
            return;
        }
        StringBuilder reason = new StringBuilder("该电影仍有");
        if (schedules > 0) reason.append(" ").append(schedules).append(" 个排片场次");
        if (favorites > 0) reason.append(reason.length() > 5 ? "、" : " ").append(favorites).append(" 条收藏");
        if (wishes > 0) reason.append(reason.length() > 5 ? "、" : " ").append(wishes).append(" 条想看");
        if (reviews > 0) reason.append(reason.length() > 5 ? "、" : " ").append(reviews).append(" 条评价");
        reason.append("，禁止删除");
        vo.setDeleteLockReason(reason.toString());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int closeExpiredMovies() {
        List<Movie> expired = movieMapper.selectList(Wrappers.<Movie>lambdaQuery()
                .in(Movie::getStatus, 0, 1)
                .lt(Movie::getReleaseDate, LocalDate.now()));
        for (Movie movie : expired) {
            Movie update = new Movie();
            update.setId(movie.getId());
            update.setStatus(2);
            movieMapper.updateById(update);
            scheduleMapper.stopSellingByMovie(movie.getId());
        }
        return expired.size();
    }

    private long nvl(Long value) {
        return value == null ? 0 : value;
    }

    private int nvlInt(Integer value) {
        return value == null ? 0 : value;
    }
}
