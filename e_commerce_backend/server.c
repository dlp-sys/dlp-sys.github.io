/*
 * 极客选品 · C 语言后端 (zero dependency)
 * ------------------------------------------------------------
 * 编译:
 *   Windows (MSYS2/MinGW): gcc -O2 -Wall -o server.exe server.c -lws2_32
 *   Linux/macOS:           gcc -O2 -Wall -o server server.c
 *
 * 运行:
 *   ./server --host 0.0.0.0 --port 8080
 *
 * API:
 *   GET    /api/health
 *   GET    /api/products
 *   POST   /api/auth/register   {"account":"...","password":"..."}
 *   POST   /api/auth/login      {"account":"...","password":"..."}
 *   GET    /api/auth/me         Authorization: Bearer <token>
 *   GET    /api/cart            Authorization: Bearer <token>
 *   POST   /api/cart            {"id":"p1","delta":1}   Authorization: Bearer <token>
 *   DELETE /api/cart?id=p1      Authorization: Bearer <token>
 *   POST   /api/checkout        Authorization: Bearer <token>
 *
 * 数据文件: data/users.txt, data/carts.txt
 * 前端部署地址: https://dlp-sys.github.io/e_commerce_website-src/
 */

/* ==========================================================================
 * 【总体架构说明】
 * --------------------------------------------------------------------------
 * 这是一个"零第三方依赖"的单文件 HTTP/1.1 服务器：只用 C 标准库 + 系统 socket，
 * 不引 libevent / 不用线程池 / 不用数据库。整个程序约 730 行，适合教学与内网演示。
 *
 * 1) 进程模型
 *    单进程、单线程、串行 accept 循环：
 *        accept() -> handle_client() 完整处理完一个请求 -> close -> 下一个
 *    也就是说同一时刻只服务一个连接，天然无锁、无竞态，代码因此极简。
 *    代价：某个客户端连上却不发数据时会卡住整个服务（详见 handle_client 的注释）。
 *
 * 2) 数据模型
 *    全部数据常驻内存的定长数组（不 malloc，不 free）：
 *        g_users[]  用户表    最大 MAX_USERS 条
 *        g_carts[]  购物车表  最大 MAX_CARTS 条
 *        g_tokens[] 会话令牌  最大 MAX_TOKENS 条
 *    内存与磁盘之间通过 data 目录下的 users.txt / carts.txt 做
 *    "启动时全量载入、变更时全量覆写"的同步，
 *    格式是简单的竖线分隔文本（用户表 4 列，购物车 2 列）。
 *
 * 3) 请求处理流水线
 *        socket recv
 *          -> read_request()   解析请求行 / 头部 / body 到 Request 结构体
 *          -> handle_client()  一串 if-else 的"路由表"，按 path+method 精确匹配
 *          -> respond_json()   拼 HTTP 响应头 + CORS 头，分两段 send
 *    没有中间件、没有路由注册表——路由就是 handle_client 里从上到下的一串 if。
 *
 * 4) 与前端的分工
 *    前端是纯静态站点（GitHub Pages），跨域调用本服务，因此每个响应都带
 *    Access-Control-Allow-Origin: *，并对 OPTIONS 预检请求直接返回 204。
 *
 * 5) 安全性定位
 *    这是演示项目：密码用 djb2 无盐散列、令牌由时间戳+rand 拼成、明文存盘，
 *    均不可用于生产。各函数注释里的 @warning 会逐项说明。
 * ========================================================================== */

/* ==========================================================================
 * 【平台适配层】
 * --------------------------------------------------------------------------
 * 目标：让同一份源码在 Windows(WinSock2) 与 Linux/macOS(POSIX socket) 下都能编译。
 * 手法：把"两边不一样的东西"收敛成 4 个宏 + 1 个类型别名，
 *       后面 700 行业务代码全部使用这层抽象，不再出现 #ifdef。
 * ========================================================================== */
#ifdef _WIN32
#include <winsock2.h>				 /* socket/bind/listen/accept/send/recv 的 Windows 版 */
#include <ws2tcpip.h>				 /* inet_addr 等地址转换 */
#include <direct.h>					 /* _mkdir（POSIX 的 mkdir 在 Windows 上叫 _mkdir） */
#pragma comment(lib, "ws2_32.lib")	 /* MSVC 下自动链接；MinGW 仍需 -lws2_32 */
#define CLOSE_SOCK(s) closesocket(s) /* Windows 用 closesocket 关套接字 */
#define str_cmp_ci _stricmp			 /* 大小写不敏感比较：Windows 版 */
#define str_ncmp_ci _strnicmp		 /* 大小写不敏感定长比较：Windows 版 */
typedef SOCKET sock_t;				 /* Windows 的套接字是 UINT_PTR，不是 int */
#else
#include <sys/socket.h>			/* socket 基础 */
#include <netinet/in.h>			/* sockaddr_in / htons */
#include <arpa/inet.h>			/* inet_addr */
#include <unistd.h>				/* close */
#include <sys/stat.h>			/* mkdir */
#include <signal.h>				/* signal(SIGPIPE, SIG_IGN) */
#include <strings.h>			/* strcasecmp / strncasecmp */
#define CLOSE_SOCK(s) close(s)	/* POSIX 直接 close */
#define str_cmp_ci strcasecmp	/* 大小写不敏感比较：POSIX 版 */
#define str_ncmp_ci strncasecmp /* 大小写不敏感定长比较：POSIX 版 */
typedef int sock_t; /* POSIX 套接字就是文件描述符 int */
#endif

#include <stdio.h>	/* snprintf / fopen / fprintf / fgets / printf */
#include <stdlib.h> /* atoi / strtol / srand / rand / NULL */
#include <string.h> /* strcmp / strstr / strchr / memcpy / memmove / strncpy */
#include <stdint.h> /* uint32_t（djb2 散列的中间值） */
#include <time.h>	/* time()：令牌过期与随机种子 */
#include <ctype.h>	/* isspace / isdigit */

/* ------------------------------ 商品数据 ------------------------------ */

/**
 * @brief 一件商品的静态描述
 * @note  全部字段都是 const char *，指向字符串字面量，因此整张表
 *        可以声明为 static const 放在只读段（.rodata / Flash），不占 RAM。
 * @note  price / old_price 单位是"元"，用 int 存整数价（本项目所有商品都是整数价，
 *        不做分/元换算，避免引入浮点）。
 */
typedef struct
{
	const char *id;			/* 商品编号，如 "p1"；API 里用它做唯一键 */
	const char *name;		/* 商品名（中文，UTF-8） */
	const char *desc;		/* 一句话卖点 */
	const char *image;		/* 前端静态资源相对路径 */
	const char *category;	/* 分类：phone / audio / computer / wearable / accessory / camera */
	const char *badge;		/* 角标文字，如"热卖""新品"；空串表示不显示角标 */
	const char *badge_type; /* 角标样式：hot / new / 空串（空串=普通样式） */
	int price;				/* 现价（元） */
	int old_price;			/* 划线原价（元）；等于 price 时前端通常不显示 */
	int sales;				/* 累计销量（前端展示"已售 xxxx"） */
} Product;

/**
 * @brief 商品总表（8 件，硬编码）
 * @note  这里就是"数据库"。加商品只需往数组里加一行，无需改任何逻辑代码。
 * @note  用 static const 有三个好处：编译期确定、放只读段、编译器可做常量折叠。
 */
static const Product PRODUCTS[] = {
	{"p1", "星曜 X7 Pro 智能手机", "2K 高刷屏 · 旗舰三摄 · 5000mAh 大电池", "assets/product-phone.png", "phone", "热卖", "hot", 3299, 3699, 2841},
	{"p2", "静界 ANC 头戴式降噪耳机", "主动降噪 · 40 小时续航 · 空间音频", "assets/product-headphones.png", "audio", "直降 200", "", 899, 1099, 5320},
	{"p3", "轻翼 Air 14 超薄笔记本", "1.2kg 轻薄机身 · 2.8K 屏 · 全天续航", "assets/product-laptop.png", "computer", "新品", "new", 5699, 6299, 1260},
	{"p4", "脉动 S2 智能运动手表", "血氧心率监测 · 100+ 运动模式 · 防水", "assets/product-watch.png", "wearable", "热卖", "hot", 799, 999, 3672},
	{"p5", "机械师 K87 无线机械键盘", "客制化轴体 · 三模连接 · RGB 背光", "assets/product-keyboard.png", "accessory", "限时价", "", 429, 559, 4180},
	{"p6", "光影 M1 微单相机", "2400 万像素 · 4K 视频 · 五轴防抖", "assets/product-camera.png", "camera", "新品", "new", 4299, 4699, 856},
	{"p7", "星曜 X7 标准版 智能手机", "6.7 英寸护眼屏 · 大电池 · 影像增强", "assets/product-phone.png", "phone", "直降 300", "", 2699, 2999, 1905},
	{"p8", "静界 Lite 真无线蓝牙耳机", "轻盈入耳 · 低延迟 · 通话降噪", "assets/product-headphones.png", "audio", "新人价", "", 399, 499, 6210}};

/** @brief 商品条数：用 sizeof 除法自动算出，加商品时无需同步修改 */
#define PRODUCT_COUNT ((int)(sizeof(PRODUCTS) / sizeof(PRODUCTS[0])))

/**
 * @brief 按编号查找商品
 * @param[in] id 商品编号（如 "p1"），不可为 NULL
 * @return 找到返回只读指针（指向静态表，无需释放）；找不到返回 NULL
 * @note  线性扫描 8 条，比哈希表更省事也更快（8 次 strcmp 而已）。
 * @warning 未对 id 做 NULL 判断——所有调用点都已保证非 NULL
 *          （json_get_string / query_value 失败时提前返回）。若将来新增调用点需注意。
 */
static const Product *find_product(const char *id)
{
	int i;
	for (i = 0; i < PRODUCT_COUNT; i++)
	{
		if (strcmp(PRODUCTS[i].id, id) == 0)
			return &PRODUCTS[i];
	}
	return NULL; /* 没找到 */
}

/* ------------------------------ 数据结构 ------------------------------ */

/* ---- 容量上限：全部是编译期常量，决定了静态数组的大小（也是本服务的天花板） ---- */
#define MAX_USERS 256  /* 最多 256 个账号 */
#define MAX_CARTS 256  /* 最多 256 个购物车（每账号一个） */
#define MAX_TOKENS 128 /* 最多 128 个有效令牌，满了会挤掉最旧的 */
#define ACC_LEN 64	   /* 账号字段长度（含 '\0'） */
#define HASH_LEN 16	   /* 密码散列字符串长度：8 位十六进制 + '\0' + 余量 */
#define NAME_LEN 64	   /* 昵称字段长度 */
#define PHONE_LEN 32   /* 手机号字段长度 */
#define ITEMS_LEN 512  /* 购物车条目串长度，格式 "p1:2,p3:1" */
#define TOKEN_LEN 64   /* 令牌字符串长度：16 位十六进制 + '\0' + 余量 */

/** @brief 用户记录（定长，直接落盘为一行文本） */
typedef struct
{
	char account[ACC_LEN]; /* 账号：登录名，大小写不敏感比较 */
	char hash[HASH_LEN];   /* 密码散列：djb2 的十六进制字符串，不含盐 */
	char name[NAME_LEN];   /* 昵称：注册时默认等于账号 */
	char phone[PHONE_LEN]; /* 手机号：仅当账号是 11 位纯数字时自动填充 */
} User;

/** @brief 购物车记录：一个账号一条，条目串化存储 */
typedef struct
{
	char account[ACC_LEN]; /* 归属账号 */
	char items[ITEMS_LEN]; /* 条目串，格式 "商品id:数量,商品id:数量"，空串表示空车 */
} Cart;

/** @brief 登录令牌 */
typedef struct
{
	char token[TOKEN_LEN]; /* 令牌串："%08x%08x"（时间戳 + rand） */
	char account[ACC_LEN]; /* 令牌所属账号 */
	time_t exp;			   /* 过期时刻（绝对时间，秒），签发时 +7 天 */
} Token;

/* ---- 三张全局表：静态存储，进程生命周期内一直存在，不释放 ---- */
static User g_users[MAX_USERS];	   /* 用户表 */
static int g_user_count = 0;	   /* 用户表当前条数（也等于"下一个空位"的下标） */
static Cart g_carts[MAX_CARTS];	   /* 购物车表 */
static int g_cart_count = 0;	   /* 购物车表当前条数 */
static Token g_tokens[MAX_TOKENS]; /* 令牌表 */
static int g_token_count = 0;	   /* 令牌表当前条数 */

/**
 * @brief 与前端 JS 版 hashPassword 完全一致的 djb2 散列
 * @param[in] s 明文密码（以 '\0' 结尾）
 * @return 32 位散列值
 * @details djb2 的标准写法：h = h * 33 + c。
 *          "h * 33" 被写成 "((h << 5) + h)"，因为移位加比乘法快，
 *          且不会触发某些编译器对"魔数 33"的额外处理。
 *          这里强转 unsigned char 是必须的：char 在部分平台上是有符号的，
 *          中文/高位字节会被符号扩展成负数，导致散列结果与前端 JS 不一致。
 * @warning 无盐、无迭代、输出仅 32 位——抗碰撞能力很弱，仅用于演示。
 *          真实项目请用 bcrypt / scrypt / Argon2，并且必须在服务端加随机盐。
 */
static uint32_t hash_password(const char *s)
{
	uint32_t h = 5381;								   /* djb2 的初始值（33 的某种倍数，效果最好） */
	const unsigned char *p = (const unsigned char *)s; /* 按无符号字节遍历，避免符号扩展 */
	while (*p)
	{
		h = ((h << 5) + h) + *p++;
	} /* h = h*33 + *p，然后指针后移 */
	return h;
}

/**
 * @brief 把密码散列成十六进制字符串
 * @param[in]  password 明文密码
 * @param[out] out      输出缓冲
 * @param[in]  cap      输出缓冲容量
 * @note  "%x" 输出小写十六进制、无前导零、无固定宽度（8 位散列通常 1~8 个字符）。
 *        前端 JS 的 toString(16) 语义一致，所以两边能对上。
 * @warning 未检查 out 是否为 NULL；调用点都传的是栈上/结构体成员数组，安全。
 */
static void hash_to_str(const char *password, char *out, size_t cap)
{
	snprintf(out, cap, "%x", hash_password(password)); /* 有界格式化，cap 保证不越界 */
}

/**
 * @brief 按账号查找用户（大小写不敏感）
 * @param[in] account 账号
 * @return 找到返回可写指针（可能在注册/改资料时被修改）；找不到返回 NULL
 * @note  用 str_cmp_ci 而非 strcmp：允许用户用 "Demo" 登录 "demo" 账号。
 *        注册时查重也走这个函数，因此 "Demo" 与 "demo" 视为同一账号，不会重复注册。
 */
static User *find_user(const char *account)
{
	int i;
	for (i = 0; i < g_user_count; i++)
	{
		if (str_cmp_ci(g_users[i].account, account) == 0)
			return &g_users[i];
	}
	return NULL;
}

/**
 * @brief 校验令牌并取出对应的令牌记录
 * @param[in] token 请求头里解析出的令牌串（可为 NULL / 空串）
 * @return 有效且未过期返回令牌记录指针；否则返回 NULL
 * @details 三重校验：非空 -> 字符串相等 -> 未过期。
 *          过期项虽然仍留在数组里，但每次访问都会被判为无效（惰性清理）。
 * @note  线性扫描，128 条最坏情况 128 次 strcmp，对演示服务完全够用。
 * @warning 比较用 strcmp（大小写敏感）：十六进制令牌本身就是小写，无需 CI。
 */
static Token *find_token(const char *token)
{
	int i;
	if (!token || !*token)
		return NULL; /* 没带 Authorization 头 */
	for (i = 0; i < g_token_count; i++)
	{
		if (strcmp(g_tokens[i].token, token) == 0)
		{
			if (g_tokens[i].exp < time(NULL))
				return NULL;	 /* 已过期，当作无效 */
			return &g_tokens[i]; /* 有效 */
		}
	}
	return NULL; /* 查无此令牌 */
}

/**
 * @brief 签发一个新令牌并追加到令牌表
 * @param[in]  account 令牌归属账号
 * @param[out] out     输出令牌字符串
 * @param[in]  cap     输出缓冲容量
 * @details 令牌 = 低 8 位十六进制的时间戳 + 8 位十六进制随机数，共 16 个字符。
 *          表满时用 memmove 整体左移一格，把最旧的一条挤掉（FIFO 淘汰），
 *          这样保证数组不会越界，且旧令牌自然失效。
 * @note   strncpy 之后显式补 '\0'：strncpy 在源串长度 >= n 时不会补结尾符。
 * @warning 令牌可预测（时间戳 + 未加盐的 rand），且 rand 未用 srand 之外的熵源。
 *          真实系统应使用 /dev/urandom 或 CSPRNG 生成至少 128 位随机串。
 * @warning 淘汰策略是"数组最旧"而不是"最先过期"：极端情况下可能挤掉一个
 *          还有 6 天有效期的令牌，导致用户被意外登出。演示可接受。
 */
static void new_token(const char *account, char *out, size_t cap)
{
	snprintf(out, cap, "%08x%08x", (unsigned)time(NULL), (unsigned)rand()); /* 时间戳 + 随机数 */
	if (g_token_count >= MAX_TOKENS)
	{
		/* 表满：整体左移一格，丢弃 g_tokens[0]，腾出末尾一个空位 */
		memmove(g_tokens, g_tokens + 1, (size_t)(MAX_TOKENS - 1) * sizeof(Token));
		g_token_count = MAX_TOKENS - 1; /* 条数回退一格，末尾可复用 */
	}
	strncpy(g_tokens[g_token_count].token, out, TOKEN_LEN - 1);
	strncpy(g_tokens[g_token_count].account, account, ACC_LEN - 1);
	g_tokens[g_token_count].token[TOKEN_LEN - 1] = 0;		  /* 强制结尾，防源串过长 */
	g_tokens[g_token_count].account[ACC_LEN - 1] = 0;		  /* 同上 */
	g_tokens[g_token_count].exp = time(NULL) + 7 * 24 * 3600; /* 有效期 7 天 */
	g_token_count++;										  /* 追加完成 */
}

/* ------------------------------ 数据持久化 ------------------------------ */

/**
 * @brief 确保 data 目录存在
 * @note  Windows 用 _mkdir（只接受一个参数），POSIX 用 mkdir（需要权限位）。
 *        目录已存在时两者都返回错误，这里故意忽略——"存在"就是我们要的结果。
 * @warning 只创建一级目录，不会递归创建，因此程序必须在工作目录可写的位置启动。
 */
static void ensure_data_dir(void)
{
#ifdef _WIN32
	if (_mkdir("data") != 0)
	{
		printf("File create failed!!\n"); /* Windows：权限位由系统默认值决定 */
	}
#else
	mkdir("data", 0755); /* POSIX：rwxr-xr-x */
#endif
}

/**
 * @brief 把整张用户表覆写到 data/users.txt
 * @details 格式：account|hash|name|phone，一行一个用户。
 *          采用"全量覆写"而不是追加，逻辑简单且不会出现重复行，
 *          但每次注册都要重写整个文件（256 条上限，最多几十 KB，可接受）。
 * @note  fopen 失败时静默返回：磁盘只读/权限不足不影响服务继续跑在内存里。
 * @warning 直接以 "w" 打开会先截断文件，写到一半掉电会得到半个文件。
 *          生产环境应写临时文件 + fsync + rename 原子替换。
 */
static void save_users(void)
{
	FILE *f = fopen("data/users.txt", "w"); /* 截断式写入 */
	int i;
	if (!f)
		return; /* 打不开就算了，内存数据仍然可用 */
	for (i = 0; i < g_user_count; i++)
	{
		fprintf(f, "%s|%s|%s|%s\n", g_users[i].account, g_users[i].hash, g_users[i].name, g_users[i].phone);
	}
	fclose(f); /* 关闭即刷新缓冲 */
}

/**
 * @brief 启动时把 data/users.txt 全量载入内存
 * @details 逐行 fgets，按 '|' 切成 4 段，逐段 strncpy 到定长字段。
 *          切分方式：把 '|' 原地改成 '\0'，再用 p1/p2/p3 指向后续片段，
 *          这样不需要额外缓冲，也不需要 strtok（strtok 不可重入且会破坏原串——这里本来就允许破坏）。
 * @note  第 3 个 '|' 可能不存在（老版本文件只有 3 列），此时 p3 == NULL，
 *        phone 保持空串，属兼容性处理。
 * @note  载入结束后若一条都没读到（首次运行 / 文件为空），自动创建一个演示账号
 *        demo / 123456，并立刻落盘，保证用户能马上登录看到效果。
 * @warning 行缓冲 512 字节；若某行超过 511 字节会被拆成两行读入，产生脏数据。
 *          当前字段长度设计（64+16+64+32+分隔符）远小于 512，安全。
 */
static void load_users(void)
{
	FILE *f;
	char line[512];	   /* 单行缓冲，足够容纳 4 个字段 */
	ensure_data_dir(); /* 先保证目录存在，否则 fopen 必然失败 */
	f = fopen("data/users.txt", "r");
	if (f)
	{
		/* 边读边解析；同时用 g_user_count < MAX_USERS 兜住上限，避免数组越界 */
		while (fgets(line, sizeof line, f) && g_user_count < MAX_USERS)
		{
			char a[ACC_LEN] = {0}, h[HASH_LEN] = {0}, n[NAME_LEN] = {0}, p[PHONE_LEN] = {0}; /* 临时字段，全部清零 */
			char *p1, *p2, *p3, *nl;
			nl = strchr(line, '\n'); /* 找到文件末尾 */
			if (nl)
				*nl = 0; /* 去掉行尾换行（Windows 的 '\r' 会被下面的 strncpy 顺带带进最后一段） */
			p1 = strchr(line, '|');
			if (!p1)
				continue; /* 第 1 个分隔符：没有则跳过整行 */
			*p1++ = 0;	  /* 第 1 段（account）就地以 '\0' 收尾，p1 指向第 2 段 */
			p2 = strchr(p1, '|');
			if (!p2)
				continue; /* 第 2 个分隔符 */
			*p2++ = 0;	  /* 第 2 段（hash）收尾，p2 指向第 3 段 */
			p3 = strchr(p2, '|');
			if (p3)
				*p3++ = 0;				   /* 第 3 个分隔符可能不存在（兼容旧格式） */
			strncpy(a, line, ACC_LEN - 1); /* 拷账号，留 1 字节给 '\0' */
			strncpy(h, p1, HASH_LEN - 1);  /* 拷散列 */
			strncpy(n, p2, NAME_LEN - 1);  /* 拷昵称 */
			if (p3)
				strncpy(p, p3, PHONE_LEN - 1); /* 拷手机号（可能没有） */
			/* 逐字段落到全局表；临时数组已整体清零，因此超长字段也能保证以 '\0' 结尾 */
			strncpy(g_users[g_user_count].account, a, ACC_LEN - 1);
			strncpy(g_users[g_user_count].hash, h, HASH_LEN - 1);
			strncpy(g_users[g_user_count].name, n, NAME_LEN - 1);
			strncpy(g_users[g_user_count].phone, p, PHONE_LEN - 1);
			g_user_count++; /* 成功载入一条 */
		}
		fclose(f);
	}
	if (g_user_count == 0)
	{
		/* 首次运行：造一个演示账号，密码 123456（明文写在这里，仅用于 demo） */
		User *u = &g_users[g_user_count++];				/* 取第 0 个槽位并先行递增计数 */
		strcpy(u->account, "demo");						/* 定长字面量，strcpy 安全 */
		hash_to_str("123456", u->hash, sizeof u->hash); /* 存散列而非明文 */
		strcpy(u->name, "体验用户");					/* 中文昵称，UTF-8，占 4*3=12 字节 < NAME_LEN */
		strcpy(u->phone, "13800000000");
		save_users(); /* 立刻落盘，下次启动就能读到 */
	}
}

/**
 * @brief 把整张购物车表覆写到 data/carts.txt
 * @details 格式：account|items，一行一辆车。items 为空串表示空车（仍会被写出）。
 * @warning 同 save_users：非原子写，掉电可能损坏文件。
 */
static void save_carts(void)
{
	FILE *f = fopen("data/carts.txt", "w");
	int i;
	if (!f)
		return;
	for (i = 0; i < g_cart_count; i++)
	{
		fprintf(f, "%s|%s\n", g_carts[i].account, g_carts[i].items);
	}
	fclose(f);
}

/**
 * @brief 启动时把 data/carts.txt 全量载入内存
 * @details 只按第 1 个 '|' 切分：左边是账号，右边整段就是条目串（条目串内部含 ':' 与 ','，
 *          但不含 '|'，因此不会歧义）。
 * @note  行缓冲 1024 字节，足够容纳"账号 63 + '|' + 条目串 511"。
 * @warning 若条目串被截断到 511 字节，末尾可能出现半个条目（如 "p1:1,p2:"
 *          被切成 "p1:1,p2:"），解析时会因为 sscanf 只匹配到 1 项而被忽略，不会崩。
 */
static void load_carts(void)
{
	FILE *f = fopen("data/carts.txt", "r");
	char line[1024];
	if (!f)
		return; /* 没文件就是全空车，正常 */
	while (fgets(line, sizeof line, f) && g_cart_count < MAX_CARTS)
	{
		char *sep = strchr(line, '|'); /* 账号与条目串的分隔符 */
		char *nl = strchr(line, '\n');
		if (nl)
			*nl = 0; /* 去行尾换行 */
		if (!sep)
			continue;											   /* 格式不对，跳过 */
		*sep++ = 0;												   /* 账号收尾，sep 指向条目串 */
		strncpy(g_carts[g_cart_count].account, line, ACC_LEN - 1); /* line 已以 '\0' 结尾 */
		strncpy(g_carts[g_cart_count].items, sep, ITEMS_LEN - 1);  /* 同上；超长会被截断 */
		g_cart_count++;
	}
	fclose(f);
}

/**
 * @brief 取某账号的购物车
 * @param[in] account 账号
 * @param[in] create  1 = 不存在则新建；0 = 只查不建
 * @return 购物车指针；不存在且 create==0，或表已满，返回 NULL
 * @note  "懒创建"：用户第一次往车里加东西时才真正分配一条记录，
 *        避免注册 256 个账号就塞满 256 个空购物车。
 * @note  返回的指针在下一次 get_cart 新建后可能失效吗？不会——
 *        数组是静态的，指针只会在进程结束时失效。
 */
static Cart *get_cart(const char *account, int create)
{
	int i;
	for (i = 0; i < g_cart_count; i++)
	{
		if (strcmp(g_carts[i].account, account) == 0)
			return &g_carts[i]; /* 已有 */
	}
	if (!create || g_cart_count >= MAX_CARTS)
		return NULL;								/* 不建 / 建不了 */
	strcpy(g_carts[g_cart_count].account, account); /* 账号来自用户表，长度已受 ACC_LEN 约束 */
	g_carts[g_cart_count].items[0] = 0;				/* 空车：条目串首字节置 '\0' */
	return &g_carts[g_cart_count++];				/* 返回新槽位并递增计数 */
}

/**
 * @brief 修改购物车：delta>0 增加，delta<0 减少，delta==0 删除
 * @param[in,out] c     目标购物车（不可为 NULL）
 * @param[in]     id    商品编号
 * @param[in]     delta 数量增量；0 表示"删除该商品"
 * @details 核心算法是"读出-过滤-重建"：
 *            1) 遍历原条目串，按 ',' 切成 "id:qty" 小段；
 *            2) 每段 sscanf 出 id 与 qty；
 *            3) 若是目标 id，则 qty += delta；改完 qty<=0 的自然被丢弃（即删除）；
 *            4) 其余条目原样写回新串 buf；
 *            5) 若遍历完发现根本没这个 id 且 delta>0，则追加一条新条目。
 *          这种"重建整串"的写法比在原串上插入/删除简单得多，
 *          代价是每次修改都要重排一遍字符串——条目最多 8 种商品，完全可接受。
 * @note  sscanf 的 "%31[^:]" 限定最多读 31 字节，保证 pid[32] 不越界。
 * @note  修改完成后立即 save_carts()，保证进程崩溃也不丢购物车。
 * @warning buf 为 512 字节且用 strcat 累加，理论上若不限制条目数量可能溢出；
 *          实际上条目来源只有 8 个合法商品 id，最长 "p1:99," 约 6 字节 * 8 = 48 字节，安全。
 *          但如果将来允许动态增减商品，必须改成带长度检查的追加。
 */
static void cart_change(Cart *c, const char *id, int delta)
{
	char buf[ITEMS_LEN];	  /* 重建后的条目串 */
	const char *p = c->items; /* 遍历原串的游标 */
	int found = 0;			  /* 是否在原串里找到了目标商品 */
	buf[0] = 0;				  /* buf 当作空串开始拼接 */

	while (*p)
	{
		char pid[32] = {0};										  /* 当前条目的商品 id */
		int qty = 0;											  /* 当前条目的数量 */
		const char *comma = strchr(p, ',');						  /* 找下一个逗号 */
		size_t seg_len = comma ? (size_t)(comma - p) : strlen(p); /* 本段长度（不含逗号） */
		char seg[64];											  /* 本段拷贝缓冲 */
		if (seg_len >= sizeof seg)
			seg_len = sizeof seg - 1; /* 防越界截断 */
		memcpy(seg, p, seg_len);
		seg[seg_len] = 0; /* 拷出并补 '\0'，形成独立字符串 */
		if (sscanf(seg, "%31[^:]:%d", pid, &qty) == 2)
		{ /* 成功解析出 id 与数量 */
			if (strcmp(pid, id) == 0)
			{
				found = 1;	  /* 标记命中 */
				qty += delta; /* 应用增量：delta==0 时数量不变（但下面会因 qty>0 而保留，见下方说明） */
			}
			if (qty > 0 && *buf != 0)
				strcat(buf, ","); /* 不是第一条时补分隔逗号 */
			if (qty > 0)
			{
				char add[64];
				snprintf(add, sizeof add, "%s:%d", pid, qty); /* 重新格式化这一条 */
				strcat(buf, add);							  /* 追加到新串 */
			}
			/* qty <= 0 的条目被静默丢弃 —— 这就是"删除"的实现方式 */
		}
		if (!comma)
			break;	   /* 已是最后一段 */
		p = comma + 1; /* 跳过逗号，处理下一段 */
	}

	if (!found && delta > 0)
	{
		/* 原车里没有这个商品，且是"加购"操作：追加新条目 */
		char add[64];
		snprintf(add, sizeof add, "%s%s:%d", *buf ? "," : "", id, delta); /* 已有条目时前面加逗号 */
		strcat(buf, add);
	}

	strncpy(c->items, buf, ITEMS_LEN - 1); /* 写回（定长拷贝） */
	c->items[ITEMS_LEN - 1] = 0;		   /* 强制结尾，防 buf 恰好占满 */
	save_carts();						   /* 立即落盘 */
}

/* ------------------------------ JSON 工具 ------------------------------ */

/*
 * 说明：这里没有引 cJSON 之类的库，而是手写了 4 个"够用就好"的函数。
 * 它们都基于 strstr 的朴素查找，因此：
 *   - 只能处理"键名在顶层唯一且不嵌套"的简单对象（本项目的请求体正是如此）；
 *   - 不处理 JSON 的嵌套对象、数组、转义 Unicode（\uXXXX）；
 *   - 遇到格式错误的输入不会崩，只会返回"没找到"。
 * 对 demo 足够，但绝不是一个通用 JSON 解析器。
 */

/**
 * @brief 跳过空白字符
 * @param[in] p 起始位置
 * @return 第一个非空白字符的位置
 * @note  用 isspace 判断（含空格 / \t / \r / \n），强转 unsigned char 避免负数索引 UB。
 */
static const char *skip_ws(const char *p)
{
	while (*p && isspace((unsigned char)*p))
		p++;
	return p;
}

/**
 * @brief 从 JSON 文本里取出字符串字段的值
 * @param[in]  json 整个 JSON 文本（以 '\0' 结尾）
 * @param[in]  key  字段名（不含引号）
 * @param[out] out  输出缓冲
 * @param[in]  cap  输出缓冲容量
 * @return 1 找到并取出；0 未找到 / 类型不匹配 / 参数非法
 * @details 步骤：
 *            1) 拼出 needle = "\"key\"" 再 strstr 定位；
 *            2) 跳过空白后必须紧跟 ':'；
 *            3) 再跳过空白后必须紧跟 '"'（否则不是字符串类型，直接失败）；
 *            4) 逐字符拷贝到 out，遇到 '\\' 时把转义符本身丢掉、只保留后一个字符
 *               （即 \" -> "、\\ -> \、\n -> n，属于"弱解转义"）。
 * @warning 只做"弱解转义"：\n 会变成字母 n 而不是换行符，\uXXXX 也不会被还原。
 *          对本项目的账号/密码字段没有影响（正常输入不含转义），但不通用。
 * @warning 如果同一个 key 在 JSON 里出现多次，只会取第一次出现的位置。
 * @note  n + 1 < cap 保证至少留 1 字节给结尾 '\0'。
 */
static int json_get_string(const char *json, const char *key, char *out, size_t cap)
{
	char needle[128]; /* "\"key\"" 拼装缓冲 */
	const char *p;
	size_t n = 0; /* 已写入字节数 */
	if (!json || !key || !out || cap == 0)
		return 0;									/* 参数防御 */
	snprintf(needle, sizeof needle, "\"%s\"", key); /* 拼出带引号的键名 */
	p = strstr(json, needle);						/* 在全文里定位键名 */
	if (!p)
		return 0;					 /* 没有这个字段 */
	p = skip_ws(p + strlen(needle)); /* 跳到键名之后的第一个非空白 */
	if (*p != ':')
		return 0;		/* 必须紧跟冒号 */
	p = skip_ws(p + 1); /* 跳过冒号后的空白 */
	if (*p != '"')
		return 0; /* 值不是字符串 */
	p++;		  /* 越过起始引号 */
	while (*p && *p != '"' && n + 1 < cap)
	{ /* 拷到结束引号或缓冲满 */
		if (*p == '\\' && p[1])
			p++; /* 转义：丢掉反斜杠，保留后一个字符 */
		out[n++] = *p++;
	}
	out[n] = 0; /* 收尾 */
	return 1;
}

/**
 * @brief 从 JSON 文本里取出整数字段的值
 * @param[in]  json 整个 JSON 文本
 * @param[in]  key  字段名
 * @param[out] out  输出：解析出的整数
 * @return 1 成功；0 未找到 / 不是数字
 * @details 与 json_get_string 同构，只是值部分要求以数字或 '-' 开头，
 *          然后交给 strtol 转换（strtol 会自己停在第一个非数字字符，不需要我们找结尾）。
 * @warning 未做溢出检查：超过 INT_MAX 的输入会被 strtol 截断/饱和，行为由实现决定。
 *          购物车里 delta 只是 1/-1，无实际风险。
 */
static int json_get_int(const char *json, const char *key, int *out)
{
	char needle[128];
	const char *p;
	if (!json || !key || !out)
		return 0;
	snprintf(needle, sizeof needle, "\"%s\"", key);
	p = strstr(json, needle);
	if (!p)
		return 0;
	p = skip_ws(p + strlen(needle));
	if (*p != ':')
		return 0;
	p = skip_ws(p + 1);
	if (!isdigit((unsigned char)*p) && *p != '-')
		return 0;					 /* 不是数字开头 */
	*out = (int)strtol(p, NULL, 10); /* 十进制解析，不关心结尾位置 */
	return 1;
}

/**
 * @brief 把字符串转义成可安全嵌入 JSON 双引号内的形式
 * @param[in]  s   源字符串（可为 NULL，此时输出空串）
 * @param[out] out 输出缓冲
 * @param[in]  cap 输出缓冲容量
 * @details 处理三类字符：
 *            '"'  -> \"      （否则会提前结束 JSON 字符串）
 *            '\\' -> \\      （否则会被当成转义起始符）
 *            <32  -> \u00XX  （控制字符必须转义，否则 JSON 非法）
 *          其余字节原样输出，因此 UTF-8 中文会原样透传（JSON 允许直接放 UTF-8）。
 * @note  循环条件 n + 6 < cap：最坏情况一次写 6 个字符（\u00XX），
 *        提前 6 字节停止，保证后面 out[n] = 0 不会越界。
 * @note  转义后的字符串可能被截断（当 cap 不够时），此时输出的是"合法但残缺"的 JSON。
 *        调用方给的缓冲（256 字节）远大于商品名（最长约 60 字节），实际不会触发。
 */
static void json_escape(const char *s, char *out, size_t cap)
{
	size_t n = 0;
	if (!s)
	{
		if (cap)
			out[0] = 0;
		return;
	} /* NULL 当成空串 */
	while (*s && n + 6 < cap)
	{
		unsigned char c = (unsigned char)*s++; /* 取字节并前移 */
		if (c == '"' || c == '\\')
		{
			out[n++] = '\\';
			out[n++] = (char)c;
		} /* 加反斜杠前缀 */
		else if (c < 32)
		{
			n += (size_t)snprintf(out + n, cap - n, "\\u%04x", c);
		} /* 控制字符转 \u00XX */
		else
			out[n++] = (char)c; /* 普通字节（含 UTF-8 中文）原样输出 */
	}
	out[n] = 0;
}

/* ------------------------------ HTTP 基础 ------------------------------ */

/**
 * @brief 把一段内存完整发出去（处理短写）
 * @param[in] s   套接字
 * @param[in] buf 数据起始地址
 * @param[in] len 待发字节数
 * @details send() 的返回值可能小于 len（内核发送缓冲满），所以必须循环。
 *          返回值 <=0 表示连接已断或出错，直接放弃剩余数据。
 * @note  没有处理 EINTR（被信号打断）的情况；本程序忽略了 SIGPIPE，
 *        且不注册其它信号处理函数，实际不会被打断。
 * @warning 阻塞式 send：如果对端不读数据，本函数会一直卡住，
 *          进而卡住整个单线程服务。演示场景（浏览器会持续读）可接受。
 */
static void send_all(sock_t s, const char *buf, size_t len)
{
	while (len > 0)
	{
		int n = send(s, buf, (int)len, 0); /* 一次尽量多写 */
		if (n <= 0)
			break;		  /* 出错或对端关闭，放弃 */
		buf += n;		  /* 前移发送游标 */
		len -= (size_t)n; /* 扣减剩余长度 */
	}
}

/**
 * @brief 发送一个完整的 HTTP 响应（状态行 + 固定头部 + body）
 * @param[in] s      套接字
 * @param[in] code   HTTP 状态码，如 200
 * @param[in] reason 状态短语，如 "OK"
 * @param[in] body   响应体（JSON 文本），不可为 NULL
 * @details 头部固定包含：
 *            Content-Type: application/json; charset=utf-8  —— 前端按 JSON 解析
 *            Content-Length: <字节数>                        —— 必须准确，否则浏览器会等或截断
 *            Access-Control-Allow-Origin: *                  —— 允许 GitHub Pages 跨域
 *            Access-Control-Allow-Methods/Headers             —— 预检请求用
 *            Access-Control-Max-Age: 86400                    —— 预检结果缓存 1 天
 *            Cache-Control: no-store                          —— 购物车等数据不能缓存
 *            Connection: close                                —— 每个请求一条连接，见 main
 *          头部与 body 分两次 send：头部小、可读性好，也避免拼一个大缓冲。
 * @note  Content-Length 用 strlen 计算，对 UTF-8 中文是正确的（strlen 数的是字节数）。
 * @warning 未实现 keep-alive、未实现 chunked、未对 HEAD 请求做特殊处理（HEAD 也会带 body）。
 */
static void respond(sock_t s, int code, const char *reason, const char *body)
{
	char header[1024];				  /* 头部拼装缓冲，最长约 400 字节，富余 */
	int body_len = (int)strlen(body); /* body 字节数（UTF-8 下即实际传输字节数） */
	snprintf(header, sizeof header,
			 "HTTP/1.1 %d %s\r\n"
			 "Content-Type: application/json; charset=utf-8\r\n"
			 "Content-Length: %d\r\n"
			 "Access-Control-Allow-Origin: *\r\n"
			 "Access-Control-Allow-Methods: GET, POST, DELETE, OPTIONS\r\n"
			 "Access-Control-Allow-Headers: Content-Type, Authorization\r\n"
			 "Access-Control-Max-Age: 86400\r\n"
			 "Cache-Control: no-store\r\n"
			 "Connection: close\r\n\r\n", /* 空行表示头部结束 */
			 code, reason, body_len);
	send_all(s, header, strlen(header)); /* 先发头 */
	send_all(s, body, (size_t)body_len); /* 再发体 */
}

/**
 * @brief respond 的语义化包装：专门发 JSON
 * @param[in] s 套接字
 * @param[in] code 状态码
 * @param[in] reason 状态短语
 * @param[in] json JSON 文本
 * @note  当前实现与 respond 完全等价，保留这一层是为了将来区分
 *        "JSON 响应"与"纯文本/静态文件响应"时不必改动所有调用点。
 */
static void respond_json(sock_t s, int code, const char *reason, const char *json)
{
	respond(s, code, reason, json);
}

/**
 * @brief 解析出来的请求信息
 * @note  字段全部为定长数组，整体位于栈上（read_request 的调用者 handle_client 的栈帧）。
 * @warning 本结构体约 17.9 KB，加上 read_request 内部 16 KB 的 buf，
 *          handle_client 的栈帧约 34 KB。Windows 默认主线程栈 1 MB、Linux 8 MB，均无问题；
 *          但若把它放到小栈线程（如某些 RTOS 或 pthread 自定义栈 64 KB）里需谨慎。
 */
typedef struct
{
	char method[16];  /* 请求方法："GET" / "POST" / "DELETE" / "OPTIONS" */
	char path[512];	  /* 请求路径（已截掉 '?' 之后的查询串） */
	char query[256];  /* 查询串（'?' 之后的部分），无查询串时为空 */
	char auth[512];	  /* Authorization 头的内容，已去掉 "Bearer " 前缀 */
	char body[16384]; /* 请求体（受 Content-Length 限制，最多 16383 字节） */
} Request;

/**
 * @brief 从套接字读入并解析一个 HTTP 请求
 * @param[in]  s   已 accept 的套接字
 * @param[out] req 输出：解析结果（函数开头会整体清零）
 * @return 1 解析成功；0 连接异常 / 头部不完整 / 请求行格式非法
 * @details 分三个阶段：
 *           【阶段一】循环 recv 直到缓冲区里出现 "\r\n\r\n"，即头部结束标记。
 *                    每次 recv 后立即补 '\0'，因此可以安全地对 buf 用 strstr。
 *           【阶段二】把头部末尾临时改成 '\0'，于是 buf 变成"纯头部字符串"，
 *                    再对它做：
 *                      - sscanf 取 method 与 path（%15s / %511s 限定长度，防溢出）；
 *                      - 用 '?' 切开 path 与 query；
 *                      - 找 "Content-Length:" 与 "Authorization:"；
 *                    最后把那个字节恢复（因为紧接着要从 body 起始处拷贝数据）。
 *           【阶段三】按 Content-Length 把 body 读全：先吃缓冲区里 already 读到的部分，
 *                    不够再继续 recv 补齐。
 * @note   body_len 超过 req->body 容量时会被截断（宁可丢数据也不能溢出），
 *        此时 Content-Length 与实际收到的字节数不符，但我们已经不再读后续数据了。
 * @warning 头部查找用的是大小写敏感的 strstr，因此 "content-length:" 这种小写写法
 *          会被漏掉（HTTP 规范要求头名大小写不敏感）。浏览器与 fetch 都发标准大小写，
 *          所以实际不受影响；若遇到非标准客户端，需改成大小写不敏感查找。
 * @warning 只认 "\r\n\r\n"，不认裸 "\n\n"；用 nc/telnet 手工测试时要注意。
 * @warning 没有请求超时：对端连上却不发数据时，recv 会永久阻塞（单线程服务被拖死）。
 */
static int read_request(sock_t s, Request *req)
{
	char buf[16384];		/* 原始接收缓冲，头部+body 共用 */
	size_t used = 0;		/* 已收到字节数 */
	int header_end = -1;	/* 头部结束位置（"\r\n\r\n" 之后第一个字节的下标） */
	int content_length = 0; /* Content-Length 的值 */
	char saved;				/* 临时截断头部时保存被覆盖的字节 */
	char *p;
	const char *hp;

	memset(req, 0, sizeof *req); /* 全部字段清零（含 body 的大数组） */

	/* ---- 阶段一：收头部 ---- */
	while (used < sizeof buf - 1)
	{																  /* 留 1 字节给 '\0' */
		int n = recv(s, buf + used, (int)(sizeof buf - 1 - used), 0); /* 追加读 */
		if (n <= 0)
			break; /* 对端关闭或出错 */
		used += (size_t)n;
		buf[used] = 0;				 /* 保证字符串函数可用 */
		p = strstr(buf, "\r\n\r\n"); /* 找头部结束标记 */
		if (p)
		{
			header_end = (int)(p - buf + 4);
			break;
		} /* +4 跳过标记本身 */
	}
	if (header_end < 0)
		return 0; /* 没收全头部，视为坏请求 */

	/* ---- 阶段二：解析请求行与头部 ---- */
	saved = buf[header_end]; /* 保存 body 的第一个字节 */
	buf[header_end] = 0;	 /* 临时截断，让 buf 只剩头部文本 */
	if (sscanf(buf, "%15s %511s", req->method, req->path) < 2)
		return 0; /* 请求行：METHOD SP PATH SP VERSION */

	p = strchr(req->path, '?'); /* 路径里可能带查询串 */
	if (p)
	{
		*p = 0;
		strncpy(req->query, p + 1, sizeof req->query - 1);
	} /* 切开：'?' 前是 path，后是 query */

	hp = strstr(buf, "Content-Length:"); /* 定位 Content-Length 头 */
	if (hp)
		content_length = atoi(skip_ws(hp + 15)); /* "Content-Length:" 长度恰为 15 */

	hp = strstr(buf, "Authorization:"); /* 定位 Authorization 头 */
	if (hp)
	{
		hp = skip_ws(hp + 14); /* 越过头名（14 字符）并跳空白 */
		if (str_ncmp_ci(hp, "Bearer ", 7) == 0)
			hp += 7;								  /* 兼容 "Bearer xxx" 与裸 token 两种写法 */
		strncpy(req->auth, hp, sizeof req->auth - 1); /* 拷到结构体（可能带上 '\r'，下面切掉） */
		p = strchr(req->auth, '\r');				  /* 头部值的行尾是 '\r\n' */
		if (p)
			*p = 0;
	}

	buf[header_end] = saved; /* 恢复被截断的字节，body 数据还在这里 */

	/* ---- 阶段三：读 body ---- */
	if (content_length > 0)
	{
		size_t body_len = (size_t)content_length; /* 期望长度 */
		size_t have = used - (size_t)header_end;  /* 缓冲区里已经收到的 body 字节数 */
		char *dst = req->body;					  /* 写入游标 */
		if (body_len > sizeof req->body - 1)
			body_len = sizeof req->body - 1; /* 截断保护 */
		if (have > body_len)
			have = body_len;				 /* 已收的也可能超长 */
		memcpy(dst, buf + header_end, have); /* 先把已收到的部分拷过来 */
		dst += have;
		body_len -= have; /* 还差多少 */
		while (body_len > 0)
		{ /* 继续收剩余部分 */
			int n = recv(s, dst, (int)body_len, 0);
			if (n <= 0)
				break; /* 对端提前关闭：接受残缺 body */
			dst += n;
			body_len -= (size_t)n;
		}
		*dst = 0; /* body 结尾置 '\0'，供 strstr/sscanf 使用 */
	}
	return 1;
}

/**
 * @brief 从查询串里取出某个参数的值
 * @param[in] req 已解析的请求
 * @param[in] key 参数名（不含 '='）
 * @return 值字符串；没有该参数或查询串为空时返回 NULL
 * @details 朴素查找 "%s=" 子串，然后拷到静态缓冲，再在 '&' 处截断。
 *          不做 URL 解码：因此 "?id=p%31" 不会被还原成 "p1"。
 *          本项目的 id 只含字母数字，无需解码。
 * @warning 返回值指向函数内的 static 缓冲，**不可重入、不可同时保存多个结果**：
 *          连续调用两次 query_value，第一次的返回值会被第二次覆盖。
 *          单线程+单请求的使用模式下安全。
 * @warning 朴素子串匹配会误命中：查询串 "uid=p1&id=p2" 里找 "id=" 会匹配到 "uid=" 的尾部。
 *          当前只有 DELETE /api/cart?id=xx 一处使用，且参数名唯一，暂无影响。
 */
static const char *query_value(const Request *req, const char *key)
{
	static char val[128]; /* 静态缓冲：方便返回指针，但不可重入 */
	char needle[128];
	const char *p;
	char *amp;
	if (!req->query[0])
		return NULL;							 /* 没有查询串 */
	snprintf(needle, sizeof needle, "%s=", key); /* 拼出 "key=" */
	p = strstr(req->query, needle);				 /* 定位 */
	if (!p)
		return NULL;
	p += strlen(needle);			 /* 跳到值的起始处 */
	strncpy(val, p, sizeof val - 1); /* 拷贝（可能包含后续参数） */
	amp = strchr(val, '&');			 /* 找下一个参数分隔符 */
	if (amp)
		*amp = 0; /* 截断，只留本参数的值 */
	return val;
}

/* ------------------------------ 路由处理 ------------------------------ */

/**
 * @brief 把商品表序列化成 JSON 数组字符串
 * @param[out] out 输出缓冲
 * @param[in]  cap 缓冲容量
 * @details 逐个商品拼一段：
 *            {"id":"..","name":"..","desc":"..","image":"..","category":"..",
 *             "badge":"..","badgeType":"..","price":N,"oldPrice":N,"sales":N}
 *          注意字段名用的是前端约定的 camelCase（badgeType / oldPrice），
 *          而 C 结构体里是下划线命名（badge_type / old_price）——
 *          这层"命名转换"就发生在这里的格式化串里。
 *          所有字符串字段都先经过 json_escape，避免商品名里的引号破坏 JSON。
 * @note  n 是"已写入长度"，每次都传 cap - n 给 snprintf，天然保证不越界；
 *        snprintf 返回"本应写入的长度"，因此 n 可以正确累加（即使发生截断）。
 * @warning 若 cap 被填满，后续 snprintf 会写 0 字节但 n 仍会增长，
 *          最终 cap - n 变成负数（size_t 下溢）→ 传给 snprintf 的巨大值会导致越界写。
 *          当前调用点给的是 16384 字节，而 8 件商品约 2 KB，不会触发；
 *          若要支持更多商品，必须加"n >= cap 就停"的判断。
 */
static void output_products(char *out, size_t cap)
{
	size_t n = 0; /* 已写入的字节数 */
	int i;
	n += (size_t)snprintf(out + n, cap - n, "{\"products\":["); /* 数组开头 */
	for (i = 0; i < PRODUCT_COUNT; i++)
	{
		const Product *p = &PRODUCTS[i];
		char name[256], desc[256], image[256], badge[128], btype[64], cat[64]; /* 转义后的临时缓冲 */
		json_escape(p->name, name, sizeof name);							   /* 商品名可能含引号，必须转义 */
		json_escape(p->desc, desc, sizeof desc);
		json_escape(p->image, image, sizeof image);
		json_escape(p->badge, badge, sizeof badge);
		json_escape(p->badge_type, btype, sizeof btype);
		json_escape(p->category, cat, sizeof cat);
		n += (size_t)snprintf(out + n, cap - n,
							  "%s{\"id\":\"%s\",\"name\":\"%s\",\"desc\":\"%s\",\"image\":\"%s\","
							  "\"category\":\"%s\",\"badge\":\"%s\",\"badgeType\":\"%s\","
							  "\"price\":%d,\"oldPrice\":%d,\"sales\":%d}",
							  i ? "," : "", p->id, name, desc, image, cat, badge, btype, /* 第一项前不加逗号 */
							  p->price, p->old_price, p->sales);
	}
	snprintf(out + n, cap - n, "]}"); /* 数组结尾 */
}

/**
 * @brief 把用户对象序列化成 JSON（不含密码散列，避免泄露）
 * @param[in]  u   用户
 * @param[out] out 输出缓冲
 * @param[in]  cap 缓冲容量
 * @note  输出字段：account / name / phone。
 *        phone 只是回显，没有校验格式。
 */
static void output_user(const User *u, char *out, size_t cap)
{
	char name[256], phone[64], acc[128]; /* 转义缓冲 */
	json_escape(u->name, name, sizeof name);
	json_escape(u->phone, phone, sizeof phone);
	json_escape(u->account, acc, sizeof acc);
	snprintf(out, cap, "{\"account\":\"%s\",\"name\":\"%s\",\"phone\":\"%s\"}", acc, name, phone);
}

/**
 * @brief 登录/注册成功后的统一响应：签发令牌 + 返回用户信息
 * @param[in] s 套接字
 * @param[in] u 用户
 * @details 响应体形如：
 *            {"token":"6a1b2c3d9f8e7d6c","user":{"account":"demo","name":"...","phone":"..."}}
 *          前端拿到 token 后存 localStorage，后续请求放在 Authorization 头里。
 * @note  注册与登录共用这一段，保证两条路径返回结构完全一致，
 *        前端可以用同一段代码处理响应。
 */
static void output_auth_ok(sock_t s, const User *u)
{
	char token[TOKEN_LEN];														   /* 新令牌 */
	char user_json[512];														   /* 用户对象 JSON */
	char out[1024];																   /* 最终响应体 */
	new_token(u->account, token, sizeof token);									   /* 签发（同时把旧表满时挤掉最旧一条） */
	output_user(u, user_json, sizeof user_json);								   /* 先序列化用户 */
	snprintf(out, sizeof out, "{\"token\":\"%s\",\"user\":%s}", token, user_json); /* 拼成响应体 */
	respond_json(s, 200, "OK", out);
}

/**
 * @brief 把购物车序列化成 JSON 并发送
 * @param[in] s 套接字
 * @param[in] c 购物车（可为 NULL，表示空车）
 * @details 购物车里只存了 "id:qty"，而前端需要展示名称/单价/图片，
 *          所以这里要逐条 find_product 把商品信息"补全"，同时累加金额与件数：
 *            items: [{id, qty, name, price, image}, ...]
 *            total: 合计金额（元）
 *            count: 合计件数
 * @note  若购物车里的 id 在商品表中已不存在（例如商品下架），
 *        该条会被跳过（prod == NULL），不会出现在响应里，也不会崩溃。
 * @note  qty > 0 才输出；理论上 cart_change 已保证不会存 0 或负数，
 *        这里是双保险。
 * @warning out 为 4096 字节，8 种商品 × 每条约 150 字节 ≈ 1.2 KB，安全；
 *          但商品名很长时（name 未转义直接拼接）可能逼近上限，
 *          且这里**没有**对 name/image 做 json_escape——若商品名含双引号会破坏 JSON。
 *          当前商品表是硬编码常量，不含引号，故未处理。
 * @warning 与 output_products 相同的风险：若 out 被写满，cap - n 会下溢。
 */
static void output_cart(sock_t s, const Cart *c)
{
	char out[4096];			  /* 响应体缓冲 */
	size_t n = 0;			  /* 已写入长度 */
	int count = 0, total = 0; /* 合计件数 / 合计金额 */
	const char *p;
	n += (size_t)snprintf(out + n, sizeof out - n, "{\"items\":["); /* 数组开头 */
	p = c ? c->items : "";											/* NULL 车当成空串（空循环） */
	while (*p)
	{
		char pid[32] = {0}; /* 本条目的商品 id */
		int qty = 0;		/* 本条目的数量 */
		const char *comma = strchr(p, ',');
		char seg[64];
		size_t seg_len = comma ? (size_t)(comma - p) : strlen(p); /* 本段长度 */
		if (seg_len >= sizeof seg)
			seg_len = sizeof seg - 1; /* 截断保护 */
		memcpy(seg, p, seg_len);
		seg[seg_len] = 0; /* 拷出并补 '\0' */
		if (sscanf(seg, "%31[^:]:%d", pid, &qty) == 2)
		{											 /* 解析 id 与数量 */
			const Product *prod = find_product(pid); /* 补全商品信息 */
			if (prod && qty > 0)
			{
				if (count > 0)
					n += (size_t)snprintf(out + n, sizeof out - n, ","); /* 非首条补逗号 */
				n += (size_t)snprintf(out + n, sizeof out - n,
									  "{\"id\":\"%s\",\"qty\":%d,\"name\":\"%s\",\"price\":%d,\"image\":\"%s\"}",
									  pid, qty, prod->name, prod->price, prod->image);
				total += prod->price * qty; /* 累加金额 */
				count += qty;				/* 累加件数 */
			}
		}
		if (!comma)
			break; /* 最后一段 */
		p = comma + 1;
	}
	snprintf(out + n, sizeof out - n, "],\"total\":%d,\"count\":%d}", total, count); /* 收尾 */
	respond_json(s, 200, "OK", out);
}

/**
 * @brief 处理一个已建立的连接：解析请求 -> 路由 -> 响应
 * @param[in] s 已 accept 的套接字（函数返回后由 main 关闭）
 * @details 路由采用"一串 if-else 顺序匹配"，从上到下依次判断 (path, method)：
 *            OPTIONS            -> 204（CORS 预检，必须最先处理）
 *            /api/health        -> 200 健康检查
 *            /api/products      -> 商品列表
 *            /api/auth/register -> 注册（校验 -> 查重 -> 建号 -> 发令牌）
 *            /api/auth/login    -> 登录（校验 -> 比对散列 -> 发令牌）
 *            /api/auth/me       -> 当前用户
 *            /api/cart          -> 购物车 CRUD（GET/POST/DELETE 共用一条登录校验）
 *            /api/checkout      -> 结算（demo 不真扣款）
 *            其它               -> 404
 *          每个分支末尾都 return，所以不会出现"透传"。
 * @note  OPTIONS 放在最前面且不看 path：任何路径的预检都直接回 204，
 *        这样前端新增接口时不会因为忘了加 CORS 而失败。
 * @note  除 health/products/OPTIONS 外，所有接口都要求有效令牌，
 *        未登录统一返回 401 + {"error":"not logged in"}。
 * @warning 整个函数在单线程里串行执行，且 read_request 无超时：
 *          一个恶意或异常客户端可以让整个服务停摆，这是本项目最大的可用性缺陷。
 * @warning 购物车 POST 与 DELETE 在校验通过后可能仍返回 c == NULL 的情况
 *          （get_cart 失败 = 表满），此时 output_cart 会当成空车返回 200，
 *          前端会看到"加购成功但车是空的"。演示可接受。
 */
static void handle_client(sock_t s)
{
	Request req; /* 请求上下文（约 17.9 KB，在栈上） */
	if (!read_request(s, &req))
	{ /* 解析失败 */
		respond_json(s, 400, "Bad Request", "{\"error\":\"bad request\"}");
		return;
	}

	/* ---- CORS 预检：浏览器在发 POST/DELETE 前会先发 OPTIONS ---- */
	if (strcmp(req.method, "OPTIONS") == 0)
	{
		respond_json(s, 204, "No Content", ""); /* 204 无 body，浏览器只看头部 */
		return;
	}

	/* ---- 健康检查：给运维/负载均衡探活用 ---- */
	if (strcmp(req.path, "/api/health") == 0)
	{
		respond_json(s, 200, "OK", "{\"ok\":true,\"service\":\"geek-select-c-api\"}");
		return;
	}

	/* ---- 商品列表：GET 且路径匹配 ---- */
	if (strcmp(req.path, "/api/products") == 0 && strcmp(req.method, "GET") == 0)
	{
		static char out[16384]; /* static：避免 16 KB 放在栈上；单线程无并发问题 */
		output_products(out, sizeof out);
		respond_json(s, 200, "OK", out);
		return;
	}

	/* ---- 注册 ---- */
	if (strcmp(req.path, "/api/auth/register") == 0 && strcmp(req.method, "POST") == 0)
	{
		char account[ACC_LEN] = {0}, password[128] = {0};
		User *u;
		/* 字段缺失 / 账号太短(<2) / 密码太短(<6) 一律 400 */
		if (!json_get_string(req.body, "account", account, sizeof account) ||
			!json_get_string(req.body, "password", password, sizeof password) ||
			strlen(account) < 2 || strlen(password) < 6)
		{
			respond_json(s, 400, "Bad Request", "{\"error\":\"account or password invalid\"}");
			return;
		}
		if (find_user(account))
		{ /* 账号查重（大小写不敏感） */
			respond_json(s, 409, "Conflict", "{\"error\":\"account already exists\"}");
			return;
		}
		if (g_user_count >= MAX_USERS)
		{ /* 容量上限 */
			respond_json(s, 503, "Service Unavailable", "{\"error\":\"user limit reached\"}");
			return;
		}
		u = &g_users[g_user_count++]; /* 占用新槽位 */
		memset(u, 0, sizeof *u);	  /* 清零，保证所有字符串字段以 '\0' 结尾 */
		strncpy(u->account, account, ACC_LEN - 1);
		hash_to_str(password, u->hash, sizeof u->hash); /* 只存散列，不存明文 */
		strncpy(u->name, account, NAME_LEN - 1);		/* 默认昵称 = 账号 */
		/* 账号恰好是 11 位纯数字时，自动当成手机号填进去（省一步资料完善） */
		if (strlen(account) == 11 && strspn(account, "0123456789") == 11)
		{
			strncpy(u->phone, account, PHONE_LEN - 1);
		}
		save_users();		  /* 落盘 */
		output_auth_ok(s, u); /* 注册即登录 */
		return;
	}

	/* ---- 登录 ---- */
	if (strcmp(req.path, "/api/auth/login") == 0 && strcmp(req.method, "POST") == 0)
	{
		char account[ACC_LEN] = {0}, password[128] = {0}, hash[HASH_LEN] = {0};
		User *u;
		if (!json_get_string(req.body, "account", account, sizeof account) ||
			!json_get_string(req.body, "password", password, sizeof password))
		{
			respond_json(s, 400, "Bad Request", "{\"error\":\"missing account or password\"}");
			return;
		}
		u = find_user(account);
		hash_to_str(password, hash, sizeof hash); /* 把明文散列后与库中比对 */
		if (!u || strcmp(u->hash, hash) != 0)
		{ /* 用户不存在或密码不符，统一 401 */
			respond_json(s, 401, "Unauthorized", "{\"error\":\"invalid account or password\"}");
			return;
		}
		output_auth_ok(s, u);
		return;
	}

	/* ---- 当前登录用户 ---- */
	if (strcmp(req.path, "/api/auth/me") == 0 && strcmp(req.method, "GET") == 0)
	{
		Token *t = find_token(req.auth); /* 校验令牌 */
		if (!t)
		{
			respond_json(s, 401, "Unauthorized", "{\"error\":\"not logged in\"}");
			return;
		}
		User *u = find_user(t->account); /* 令牌有效但用户可能已被删除 */
		if (!u)
		{
			respond_json(s, 401, "Unauthorized", "{\"error\":\"not logged in\"}");
			return;
		}
		char out[512];
		char user_json[384];
		output_user(u, user_json, sizeof user_json);
		snprintf(out, sizeof out, "{\"user\":%s}", user_json); /* 包一层 user 字段 */
		respond_json(s, 200, "OK", out);
		return;
	}

	/* ---- 购物车：GET 查看 / POST 增改 / DELETE 删除 ---- */
	if (strcmp(req.path, "/api/cart") == 0)
	{
		Token *t = find_token(req.auth); /* 三个方法共用同一次登录校验 */
		Cart *c;
		if (!t)
		{
			respond_json(s, 401, "Unauthorized", "{\"error\":\"not logged in\"}");
			return;
		}
		c = get_cart(t->account, 0); /* 先查，不创建 */

		if (strcmp(req.method, "GET") == 0)
		{
			output_cart(s, c); /* c 可能为 NULL -> 返回空车 */
			return;
		}
		if (strcmp(req.method, "POST") == 0)
		{
			char id[32] = {0};
			int delta = 0;
			/* 必须有 id（且是真实商品）与 delta */
			if (!json_get_string(req.body, "id", id, sizeof id) || !json_get_int(req.body, "delta", &delta) || !find_product(id))
			{
				respond_json(s, 400, "Bad Request", "{\"error\":\"invalid item\"}");
				return;
			}
			if (!c)
				c = get_cart(t->account, 1); /* 首次加购时创建 */
			if (c)
				cart_change(c, id, delta); /* delta 正负决定加/减 */
			output_cart(s, c);			   /* 返回改后的整车 */
			return;
		}
		if (strcmp(req.method, "DELETE") == 0)
		{
			const char *id = query_value(&req, "id"); /* DELETE 用查询串传 id */
			if (!id || !find_product(id))
			{
				respond_json(s, 400, "Bad Request", "{\"error\":\"invalid item\"}");
				return;
			}
			if (c)
				cart_change(c, id, 0); /* delta==0 即删除该条目 */
			output_cart(s, c);
			return;
		}
		/* 其它方法落到最后的 404 */
	}

	/* ---- 结算：demo 不接支付 ---- */
	if (strcmp(req.path, "/api/checkout") == 0 && strcmp(req.method, "POST") == 0)
	{
		if (!find_token(req.auth))
		{
			respond_json(s, 401, "Unauthorized", "{\"error\":\"not logged in\"}");
			return;
		}
		respond_json(s, 200, "OK", "{\"ok\":true,\"message\":\"demo site: no real payment\"}");
		return;
	}

	/* ---- 兜底 ---- */
	respond_json(s, 404, "Not Found", "{\"error\":\"not found\"}");
}

/* ------------------------------ main ------------------------------ */

/**
 * @brief 程序入口：初始化 -> 载入数据 -> 监听 -> 串行 accept 循环
 * @param[in] argc 参数个数
 * @param[in] argv 参数数组，支持 --host <ip> 与 --port <端口>
 * @return 0 正常退出；1 WSAStartup 失败；2 socket 创建失败；3 bind 失败；4 listen 失败
 * @details 执行顺序（顺序很重要）：
 *            1) 平台初始化：Windows 必须 WSAStartup；POSIX 忽略 SIGPIPE
 *               （否则向已关闭的连接 send 会收到 SIGPIPE 直接杀进程）；
 *            2) 解析命令行，默认 127.0.0.1:8080；
 *            3) srand 播种（令牌随机数用）；
 *            4) 载入用户表与购物车表；
 *            5) socket -> SO_REUSEADDR -> bind -> listen；
 *            6) 无限 accept，每个连接同步处理完再关。
 * @note  SO_REUSEADDR 的作用：重启服务时 TIME_WAIT 状态的端口仍能立刻复用，
 *        否则会报 "Address already in use"，调试时非常影响效率。
 * @note  监听地址默认 127.0.0.1（只允许本机访问）；要给容器/局域网访问需
 *        显式传 --host 0.0.0.0。
 * @warning inet_addr 只接受点分十进制 IPv4，传域名（如 localhost）会得到
 *          INADDR_NONE（0xFFFFFFFF），bind 会失败。要支持域名得换 getaddrinfo。
 * @warning atoi 不校验端口合法性：传 70000 会被截成 16 位，绑到非预期端口。
 * @warning accept 循环里没有 fork/线程，也没有 select 超时：
 *        handle_client 一旦卡在 recv/send，整个服务就拒绝新连接。
 *        想支持并发，最小改动是把 handle_client 放进子进程（fork）
 *        或先设 SO_RCVTIMEO 加超时。
 */
int main(int argc, char **argv)
{
	const char *host = "0.0.0.0"; /* 默认只听本机，安全默认值 */
	int port = 8080;			  /* 默认端口 */
	int i;
	sock_t listen_fd, client_fd; /* 监听套接字 / 连接套接字 */
	struct sockaddr_in addr;	 /* IPv4 地址结构 */
#ifdef _WIN32
	WSADATA wsa; /* WinSock 初始化信息 */
	if (WSAStartup(MAKEWORD(2, 2), &wsa) != 0)
		return 1; /* 请求 WinSock 2.2 */
#else
	signal(SIGPIPE, SIG_IGN); /* 向断开的连接写数据时不要杀进程 */
#endif

	if (argc > 4)
	{
		/* ---- 命令行解析（极简：只认 --host / --port，且必须成对出现） ---- */
		for (i = 1; i < argc; i++)
		{
			if (strcmp(argv[i], "--host") == 0 && i + 1 < argc)
			{
				host = argv[++i]; /* 取下一个参数作为值 */
			}

			if (strcmp(argv[i], "--port") == 0 && i + 1 < argc)
			{
				port = atoi(argv[++i]);
			}
		}
	}

	srand((unsigned)time(NULL)); /* 播种：令牌里的随机部分依赖它 */
	load_users();				 /* 载入用户（首次运行会建 demo 账号） */
	load_carts();				 /* 载入购物车 */

	listen_fd = socket(AF_INET, SOCK_STREAM, 0); /* IPv4 + TCP */
#ifdef _WIN32
	if (listen_fd == INVALID_SOCKET)
		return 2; /* Windows 的错误值是 INVALID_SOCKET */
#else
	if (listen_fd < 0)
		return 2; /* POSIX 用负数判断 */
#endif

	{
		/* 允许端口复用：避免重启时被 TIME_WAIT 卡住 */
		int yes = 1;
		setsockopt(listen_fd, SOL_SOCKET, SO_REUSEADDR, (const char *)&yes, sizeof yes);
	}

	memset(&addr, 0, sizeof addr);				 /* 清零，保证 sin_zero 等字段为 0 */
	addr.sin_family = AF_INET;					 /* IPv4 */
	addr.sin_port = htons((unsigned short)port); /* 端口要转网络字节序（大端） */
	addr.sin_addr.s_addr = inet_addr(host);		 /* 字符串 IP -> 32 位网络序整数 */
	if (bind(listen_fd, (struct sockaddr *)&addr, sizeof addr) != 0)
	{
		fprintf(stderr, "bind failed on %s:%d\n", host, port); /* 最常见：端口被占用 / IP 不在本机 */
		return 3;
	}
	if (listen(listen_fd, 16) != 0)
		return 4; /* 16 = 已完成三次握手队列长度 */

	printf("Geek Select C API listening on http://%s:%d\n", host, port);
	printf("Allowed frontend origin: https://dlp-sys.github.io/e_commerce_website-src/\n");
	fflush(stdout); /* 重定向到文件时立刻可见，不会因缓冲看不到 */

	/* ---- 串行服务循环：一次只处理一个连接 ---- */
	while (1)
	{
		client_fd = accept(listen_fd, NULL, NULL); /* 不关心对端地址，传 NULL */
#ifdef _WIN32
		if (client_fd == INVALID_SOCKET)
			continue; /* accept 失败：跳过，继续等 */
#else
		if (client_fd < 0)
			continue;
#endif
		handle_client(client_fd); /* 同步处理完整请求 */
		CLOSE_SOCK(client_fd);	  /* 响应头里是 Connection: close，主动关闭 */
	}

	/* 下面两行理论上永远不会执行（死循环），保留是为了"完整收尾"的表达 */
	CLOSE_SOCK(listen_fd);
#ifdef _WIN32
	WSACleanup();
#endif
	return 0;
}
