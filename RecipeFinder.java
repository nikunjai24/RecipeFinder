package com.recipefinder;

// ═══════════════════════════════════════════════════════════════════════════
//  Recipe Finder — Single File Full-Stack Java Application
//
//  HOW TO RUN:
//    1. Save this file as RecipeFinder.java
//    2. Make sure you have Java 17+ and Maven installed
//    3. Create a minimal pom.xml (see bottom of this file) OR use:
//         mvn dependency:get ... (see README block at bottom)
//    4. Run:  mvn spring-boot:run
//    5. Open: http://localhost:8080
// ═══════════════════════════════════════════════════════════════════════════

// ── Spring Boot bootstrap ────────────────────────────────────────────────
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.CommandLineRunner;

// ── Web / REST ───────────────────────────────────────────────────────────
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;

// ── Data / JPA ───────────────────────────────────────────────────────────
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.stereotype.Service;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Autowired;
import jakarta.persistence.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

// ── Standard Java ────────────────────────────────────────────────────────
import java.util.List;
import java.util.Map;
import java.util.Optional;


// ╔══════════════════════════════════════════════════════════════════════╗
// ║  1. MAIN APPLICATION ENTRY POINT                                     ║
// ╚══════════════════════════════════════════════════════════════════════╝

@SpringBootApplication
public class RecipeFinder {

    public static void main(String[] args) {
        // Embed H2 + server config programmatically so NO application.properties needed
        System.setProperty("spring.datasource.url",              "jdbc:h2:mem:recipedb;DB_CLOSE_DELAY=-1");
        System.setProperty("spring.datasource.driver-class-name","org.h2.Driver");
        System.setProperty("spring.datasource.username",         "sa");
        System.setProperty("spring.datasource.password",         "");
        System.setProperty("spring.jpa.database-platform",       "org.hibernate.dialect.H2Dialect");
        System.setProperty("spring.jpa.hibernate.ddl-auto",      "create-drop");
        System.setProperty("spring.jpa.show-sql",                "false");
        System.setProperty("spring.h2.console.enabled",          "true");
        System.setProperty("spring.h2.console.path",             "/h2-console");
        System.setProperty("server.port",                        "8080");

        SpringApplication.run(RecipeFinder.class, args);

        System.out.println("\n╔══════════════════════════════════════════╗");
        System.out.println("║  🍳  Recipe Finder is running!           ║");
        System.out.println("║  Open: http://localhost:8080             ║");
        System.out.println("╚══════════════════════════════════════════╝\n");
    }
}


// ╔══════════════════════════════════════════════════════════════════════╗
// ║  2. MODEL — Recipe JPA Entity                                        ║
// ╚══════════════════════════════════════════════════════════════════════╝

@Entity
@Table(name = "recipes")
class Recipe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    private String name;

    private String category;         // Breakfast / Lunch / Dinner / Dessert
    private String cuisine;          // Italian / Indian / Mexican …
    private int    prepTimeMinutes;
    private int    cookTimeMinutes;
    private int    servings;
    private String difficulty;       // Easy / Medium / Hard
    private String imageUrl;

    @Column(length = 2000)
    private String description;

    @Column(length = 5000)
    private String instructions;

    @Column(length = 2000)
    private String ingredients;      // comma-separated

    // ── Constructors ──────────────────────────────────────────────────
    public Recipe() {}

    public Recipe(String name, String category, String cuisine,
                  int prep, int cook, int servings, String difficulty,
                  String imageUrl, String description,
                  String instructions, String ingredients) {
        this.name            = name;
        this.category        = category;
        this.cuisine         = cuisine;
        this.prepTimeMinutes = prep;
        this.cookTimeMinutes = cook;
        this.servings        = servings;
        this.difficulty      = difficulty;
        this.imageUrl        = imageUrl;
        this.description     = description;
        this.instructions    = instructions;
        this.ingredients     = ingredients;
    }

    // ── Getters & Setters ─────────────────────────────────────────────
    public Long   getId()               { return id; }
    public void   setId(Long id)        { this.id = id; }

    public String getName()             { return name; }
    public void   setName(String v)     { this.name = v; }

    public String getCategory()         { return category; }
    public void   setCategory(String v) { this.category = v; }

    public String getCuisine()          { return cuisine; }
    public void   setCuisine(String v)  { this.cuisine = v; }

    public int    getPrepTimeMinutes()     { return prepTimeMinutes; }
    public void   setPrepTimeMinutes(int v){ this.prepTimeMinutes = v; }

    public int    getCookTimeMinutes()     { return cookTimeMinutes; }
    public void   setCookTimeMinutes(int v){ this.cookTimeMinutes = v; }

    public int    getServings()          { return servings; }
    public void   setServings(int v)     { this.servings = v; }

    public String getDifficulty()        { return difficulty; }
    public void   setDifficulty(String v){ this.difficulty = v; }

    public String getImageUrl()          { return imageUrl; }
    public void   setImageUrl(String v)  { this.imageUrl = v; }

    public String getDescription()       { return description; }
    public void   setDescription(String v){ this.description = v; }

    public String getInstructions()      { return instructions; }
    public void   setInstructions(String v){ this.instructions = v; }

    public String getIngredients()       { return ingredients; }
    public void   setIngredients(String v){ this.ingredients = v; }

    public int    getTotalTimeMinutes()  { return prepTimeMinutes + cookTimeMinutes; }
}


// ╔══════════════════════════════════════════════════════════════════════╗
// ║  3. REPOSITORY — Database queries                                    ║
// ╚══════════════════════════════════════════════════════════════════════╝

@Repository
interface RecipeRepository extends JpaRepository<Recipe, Long> {

    // Full-text search across name, description, ingredients, cuisine, category
    @Query("SELECT r FROM Recipe r WHERE " +
           "LOWER(r.name)        LIKE LOWER(CONCAT('%',:q,'%')) OR " +
           "LOWER(r.description) LIKE LOWER(CONCAT('%',:q,'%')) OR " +
           "LOWER(r.ingredients) LIKE LOWER(CONCAT('%',:q,'%')) OR " +
           "LOWER(r.cuisine)     LIKE LOWER(CONCAT('%',:q,'%')) OR " +
           "LOWER(r.category)    LIKE LOWER(CONCAT('%',:q,'%'))")
    List<Recipe> fullTextSearch(@Param("q") String q);

    // Combined category + cuisine + difficulty filter (null = ignore)
    @Query("SELECT r FROM Recipe r WHERE " +
           "(:cat  IS NULL OR LOWER(r.category)  = LOWER(:cat))  AND " +
           "(:cui  IS NULL OR LOWER(r.cuisine)   = LOWER(:cui))  AND " +
           "(:diff IS NULL OR LOWER(r.difficulty)= LOWER(:diff))")
    List<Recipe> findByFilters(@Param("cat")  String cat,
                               @Param("cui")  String cui,
                               @Param("diff") String diff);

    // Recipes that contain a specific ingredient
    @Query("SELECT r FROM Recipe r WHERE LOWER(r.ingredients) LIKE LOWER(CONCAT('%',:ing,'%'))")
    List<Recipe> findByIngredient(@Param("ing") String ing);

    // Recipes whose total time is within a limit
    @Query("SELECT r FROM Recipe r WHERE (r.prepTimeMinutes + r.cookTimeMinutes) <= :max")
    List<Recipe> findByMaxTotalTime(@Param("max") int max);

    @Query("SELECT DISTINCT r.category FROM Recipe r ORDER BY r.category")
    List<String> findDistinctCategories();

    @Query("SELECT DISTINCT r.cuisine FROM Recipe r ORDER BY r.cuisine")
    List<String> findDistinctCuisines();
}


// ╔══════════════════════════════════════════════════════════════════════╗
// ║  4. SERVICE — Business logic                                         ║
// ╚══════════════════════════════════════════════════════════════════════╝

@Service
class RecipeService {

    private final RecipeRepository repo;

    @Autowired
    RecipeService(RecipeRepository repo) { this.repo = repo; }

    // CRUD
    public List<Recipe>     getAll()              { return repo.findAll(); }
    public Optional<Recipe> getById(Long id)      { return repo.findById(id); }
    public Recipe           create(Recipe r)       { return repo.save(r); }
    public void             delete(Long id)        { repo.deleteById(id); }

    public Recipe update(Long id, Recipe upd) {
        return repo.findById(id).map(e -> {
            e.setName(upd.getName());              e.setCategory(upd.getCategory());
            e.setCuisine(upd.getCuisine());        e.setPrepTimeMinutes(upd.getPrepTimeMinutes());
            e.setCookTimeMinutes(upd.getCookTimeMinutes()); e.setServings(upd.getServings());
            e.setDifficulty(upd.getDifficulty());  e.setDescription(upd.getDescription());
            e.setInstructions(upd.getInstructions()); e.setIngredients(upd.getIngredients());
            e.setImageUrl(upd.getImageUrl());
            return repo.save(e);
        }).orElseThrow(() -> new RuntimeException("Recipe not found: " + id));
    }

    // Search & filter
    public List<Recipe> search(String q)     { return q == null || q.isBlank() ? repo.findAll() : repo.fullTextSearch(q.trim()); }
    public List<Recipe> byIngredient(String i) { return repo.findByIngredient(i); }
    public List<Recipe> byMaxTime(int max)   { return repo.findByMaxTotalTime(max); }

    public List<Recipe> filter(String cat, String cui, String diff) {
        return repo.findByFilters(blank(cat), blank(cui), blank(diff));
    }

    public List<String> categories() { return repo.findDistinctCategories(); }
    public List<String> cuisines()   { return repo.findDistinctCuisines(); }

    private String blank(String v) {
        return (v == null || v.isBlank() || v.equalsIgnoreCase("all")) ? null : v;
    }
}


// ╔══════════════════════════════════════════════════════════════════════╗
// ║  5. REST CONTROLLER — API endpoints                                  ║
// ╚══════════════════════════════════════════════════════════════════════╝

@RestController
@RequestMapping("/api/recipes")
@CrossOrigin(origins = "*")
class RecipeController {

    private final RecipeService svc;
    @Autowired RecipeController(RecipeService svc) { this.svc = svc; }

    @GetMapping
    public List<Recipe> getAll() { return svc.getAll(); }

    @GetMapping("/{id}")
    public ResponseEntity<Recipe> getById(@PathVariable Long id) {
        return svc.getById(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/search")
    public List<Recipe> search(@RequestParam(defaultValue = "") String q) { return svc.search(q); }

    @GetMapping("/filter")
    public List<Recipe> filter(
            @RequestParam(defaultValue = "all") String category,
            @RequestParam(defaultValue = "all") String cuisine,
            @RequestParam(defaultValue = "all") String difficulty) {
        return svc.filter(category, cuisine, difficulty);
    }

    @GetMapping("/ingredient")
    public List<Recipe> byIngredient(@RequestParam String name) { return svc.byIngredient(name); }

    @GetMapping("/quick")
    public List<Recipe> quick(@RequestParam(defaultValue = "30") int maxMinutes) { return svc.byMaxTime(maxMinutes); }

    @GetMapping("/meta")
    public Map<String, List<String>> meta() {
        return Map.of(
            "categories",  svc.categories(),
            "cuisines",    svc.cuisines(),
            "difficulties", List.of("Easy", "Medium", "Hard")
        );
    }

    @PostMapping
    public ResponseEntity<Recipe> create(@Valid @RequestBody Recipe r) {
        return ResponseEntity.status(HttpStatus.CREATED).body(svc.create(r));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Recipe> update(@PathVariable Long id, @Valid @RequestBody Recipe r) {
        try { return ResponseEntity.ok(svc.update(id, r)); }
        catch (RuntimeException e) { return ResponseEntity.notFound().build(); }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        try { svc.delete(id); return ResponseEntity.noContent().build(); }
        catch (Exception e) { return ResponseEntity.notFound().build(); }
    }
}


// ╔══════════════════════════════════════════════════════════════════════╗
// ║  6. FRONTEND CONTROLLER — Serves the HTML UI at "/"                  ║
// ╚══════════════════════════════════════════════════════════════════════╝

@RestController
class FrontendController {

    /** Serves the complete single-page frontend at http://localhost:8080 */
    @GetMapping(value = "/", produces = "text/html")
    public String index() {
        return HTML;
    }

    // ── Embedded HTML / CSS / JS frontend ────────────────────────────
    private static final String HTML = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8"/>
  <meta name="viewport" content="width=device-width,initial-scale=1.0"/>
  <title>Recipe Finder</title>
  <link rel="preconnect" href="https://fonts.googleapis.com"/>
  <link href="https://fonts.googleapis.com/css2?family=Playfair+Display:wght@700;900&family=Inter:wght@400;500;600&display=swap" rel="stylesheet"/>
  <style>
    :root{--cream:#FDF8F2;--paper:#FFFFFF;--ink:#1A1208;--muted:#6B5C4A;--border:#E8DECE;--saffron:#E8813A;--sage:#6B8C6B;--radius:10px;--shadow:0 2px 16px rgba(26,18,8,.08)}
    *,*::before,*::after{box-sizing:border-box;margin:0;padding:0}
    body{font-family:'Inter',sans-serif;background:var(--cream);color:var(--ink);min-height:100vh}
    header{background:var(--ink);padding:18px 32px;display:flex;align-items:center;justify-content:space-between;position:sticky;top:0;z-index:100}
    .logo{font-family:'Playfair Display',serif;font-size:1.5rem;color:var(--cream);letter-spacing:-.5px}
    .logo span{color:var(--saffron)}
    .btn{padding:8px 18px;border-radius:6px;border:none;cursor:pointer;font-family:'Inter',sans-serif;font-size:.875rem;font-weight:600;transition:opacity .15s,transform .1s}
    .btn:hover{opacity:.88;transform:translateY(-1px)}
    .btn-primary{background:var(--saffron);color:#fff}
    .btn-secondary{background:transparent;color:var(--cream);border:1px solid rgba(255,255,255,.25)}
    .btn-danger{background:#C0442A;color:#fff}
    .btn-sm{padding:5px 12px;font-size:.8rem}
    .hero{background:linear-gradient(135deg,#2B1E10 0%,#4A3220 100%);padding:56px 32px 48px;text-align:center}
    .hero h1{font-family:'Playfair Display',serif;font-size:clamp(2rem,5vw,3.25rem);color:var(--cream);line-height:1.15;margin-bottom:10px}
    .hero h1 em{color:var(--saffron);font-style:normal}
    .hero p{color:rgba(253,248,242,.65);font-size:1.05rem;margin-bottom:28px}
    .search-bar{display:flex;max-width:580px;margin:0 auto;background:var(--paper);border-radius:50px;overflow:hidden;box-shadow:0 4px 24px rgba(0,0,0,.35)}
    .search-bar input{flex:1;padding:15px 22px;border:none;outline:none;font-family:'Inter',sans-serif;font-size:1rem;color:var(--ink);background:transparent}
    .search-bar button{padding:12px 26px;background:var(--saffron);color:#fff;border:none;cursor:pointer;font-weight:600;font-size:.95rem}
    .search-bar button:hover{background:#cf6e2a}
    .filters{display:flex;flex-wrap:wrap;gap:10px;align-items:center;padding:18px 32px;background:var(--paper);border-bottom:1px solid var(--border)}
    .filters label{font-size:.8rem;font-weight:600;color:var(--muted);text-transform:uppercase;letter-spacing:.05em}
    .filters select{padding:7px 12px;border:1px solid var(--border);border-radius:6px;font-family:'Inter',sans-serif;font-size:.875rem;color:var(--ink);background:var(--cream);cursor:pointer}
    .quick-filter{display:flex;align-items:center;gap:6px;padding:7px 14px;border:1px solid var(--border);border-radius:6px;background:var(--cream);font-size:.875rem;cursor:pointer;transition:all .15s}
    .quick-filter.active,.quick-filter:hover{border-color:var(--saffron);background:#fff5ed;color:var(--saffron)}
    .filter-count{margin-left:auto;font-size:.875rem;color:var(--muted)}
    main{padding:32px;max-width:1280px;margin:0 auto}
    .grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(280px,1fr));gap:24px}
    .card{background:var(--paper);border-radius:var(--radius);overflow:hidden;box-shadow:var(--shadow);transition:transform .2s,box-shadow .2s;cursor:pointer;border:1px solid var(--border)}
    .card:hover{transform:translateY(-4px);box-shadow:0 8px 32px rgba(26,18,8,.14)}
    .card-img{width:100%;height:190px;object-fit:cover;background:var(--border)}
    .card-img-placeholder{width:100%;height:190px;background:linear-gradient(135deg,#ede3d5 0%,#d6c8b5 100%);display:flex;align-items:center;justify-content:center;font-size:3rem}
    .card-body{padding:16px}
    .card-meta{display:flex;gap:6px;flex-wrap:wrap;margin-bottom:8px}
    .tag{padding:2px 8px;border-radius:4px;font-size:.72rem;font-weight:600;text-transform:uppercase;letter-spacing:.04em}
    .tag-category{background:#EDF3ED;color:var(--sage)}
    .tag-cuisine{background:#FFF5ED;color:var(--saffron)}
    .tag-easy{background:#EDF3ED;color:#6B8C6B}
    .tag-medium{background:#FEF9E7;color:#C49A2B}
    .tag-hard{background:#FDEDEB;color:#C0442A}
    .card-title{font-family:'Playfair Display',serif;font-size:1.15rem;margin-bottom:5px;line-height:1.3}
    .card-desc{font-size:.82rem;color:var(--muted);display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden;margin-bottom:12px}
    .card-stats{display:flex;gap:14px;font-size:.78rem;color:var(--muted);border-top:1px solid var(--border);padding-top:10px}
    .card-actions{display:flex;gap:6px;margin-top:10px}
    .overlay{position:fixed;inset:0;background:rgba(26,18,8,.55);display:none;align-items:flex-start;justify-content:center;z-index:200;padding:32px 16px;overflow-y:auto}
    .overlay.open{display:flex}
    .modal{background:var(--paper);border-radius:14px;max-width:680px;width:100%;overflow:hidden;box-shadow:0 16px 64px rgba(0,0,0,.3);animation:slideUp .25s ease}
    @keyframes slideUp{from{transform:translateY(24px);opacity:0}to{transform:translateY(0);opacity:1}}
    .modal-img{width:100%;height:260px;object-fit:cover}
    .modal-img-placeholder{width:100%;height:260px;background:linear-gradient(135deg,#ede3d5 0%,#d6c8b5 100%);display:flex;align-items:center;justify-content:center;font-size:5rem}
    .modal-body{padding:28px}
    .modal-header{display:flex;align-items:flex-start;justify-content:space-between;margin-bottom:14px}
    .modal-title{font-family:'Playfair Display',serif;font-size:1.7rem;line-height:1.2}
    .modal-close{background:none;border:none;font-size:1.4rem;cursor:pointer;color:var(--muted);flex-shrink:0;margin-left:12px}
    .modal-stats{display:flex;gap:20px;padding:12px 0;border-top:1px solid var(--border);border-bottom:1px solid var(--border);margin:14px 0;flex-wrap:wrap}
    .modal-stat .val{font-weight:600;font-size:1rem;color:var(--saffron)}
    .modal-stat .lbl{font-size:.73rem;color:var(--muted);text-transform:uppercase;letter-spacing:.04em}
    .section-heading{font-family:'Playfair Display',serif;font-size:1.1rem;margin:18px 0 8px}
    .ingredients-list{display:flex;flex-wrap:wrap;gap:6px;list-style:none}
    .ingredients-list li{background:var(--cream);border:1px solid var(--border);border-radius:20px;padding:3px 12px;font-size:.82rem}
    .instructions{font-size:.9rem;line-height:1.75;color:var(--muted);white-space:pre-line}
    .form-grid{display:grid;grid-template-columns:1fr 1fr;gap:14px}
    .form-grid .full{grid-column:1/-1}
    .form-group{display:flex;flex-direction:column;gap:5px}
    .form-group label{font-size:.8rem;font-weight:600;color:var(--muted)}
    .form-group input,.form-group select,.form-group textarea{padding:9px 12px;border:1px solid var(--border);border-radius:6px;font-family:'Inter',sans-serif;font-size:.9rem;color:var(--ink);background:var(--cream);transition:border-color .15s}
    .form-group input:focus,.form-group select:focus,.form-group textarea:focus{outline:none;border-color:var(--saffron)}
    .form-group textarea{resize:vertical;min-height:80px}
    .form-actions{display:flex;justify-content:flex-end;gap:10px;margin-top:18px}
    #toast-container{position:fixed;bottom:24px;right:24px;z-index:999;display:flex;flex-direction:column;gap:8px}
    .toast{padding:12px 18px;border-radius:8px;color:#fff;font-size:.875rem;font-weight:500;box-shadow:0 4px 16px rgba(0,0,0,.2);animation:fadeIn .2s ease}
    @keyframes fadeIn{from{opacity:0;transform:translateX(20px)}to{opacity:1;transform:translateX(0)}}
    .toast-success{background:var(--sage)}
    .toast-error{background:#C0442A}
    .empty-state{grid-column:1/-1;text-align:center;padding:64px 0;color:var(--muted)}
    .empty-state .icon{font-size:3.5rem;margin-bottom:12px}
    .loader{grid-column:1/-1;display:flex;justify-content:center;padding:64px 0}
    .spinner{width:40px;height:40px;border:3px solid var(--border);border-top-color:var(--saffron);border-radius:50%;animation:spin .7s linear infinite}
    @keyframes spin{to{transform:rotate(360deg)}}
    @media(max-width:640px){main{padding:16px}.filters{padding:12px 16px}.form-grid{grid-template-columns:1fr}.form-grid .full{grid-column:1}.hero{padding:36px 16px 32px}header{padding:14px 16px}}
  </style>
</head>
<body>

<header>
  <div class="logo">Recipe<span>Finder</span></div>
  <button class="btn btn-secondary" onclick="openAddModal()">+ Add Recipe</button>
</header>

<section class="hero">
  <h1>Find your next<br><em>favourite meal</em></h1>
  <p>Search by name, ingredient, cuisine, or keyword</p>
  <div class="search-bar">
    <input type="text" id="search-input" placeholder='Try "pasta", "chicken", "vegan"…'/>
    <button onclick="handleSearch()">Search</button>
  </div>
</section>

<div class="filters">
  <label>Category</label>
  <select id="filter-category" onchange="handleFilter()"><option value="all">All</option></select>
  <label>Cuisine</label>
  <select id="filter-cuisine" onchange="handleFilter()"><option value="all">All</option></select>
  <label>Difficulty</label>
  <select id="filter-difficulty" onchange="handleFilter()">
    <option value="all">All</option><option>Easy</option><option>Medium</option><option>Hard</option>
  </select>
  <button class="quick-filter" id="quick-30" onclick="toggleQuick()">⏱ Under 30 min</button>
  <span class="filter-count" id="result-count"></span>
</div>

<main><div class="grid" id="recipe-grid"></div></main>

<!-- Detail modal -->
<div class="overlay" id="detail-overlay" onclick="if(event.target===this)closeDetail()">
  <div class="modal" id="detail-modal">
    <div id="detail-img"></div>
    <div class="modal-body">
      <div class="modal-header">
        <h2 class="modal-title" id="detail-name"></h2>
        <button class="modal-close" onclick="closeDetail()">✕</button>
      </div>
      <div class="card-meta" id="detail-tags"></div>
      <p id="detail-desc" style="color:var(--muted);font-size:.9rem;line-height:1.65;margin-top:6px"></p>
      <div class="modal-stats" id="detail-stats"></div>
      <h3 class="section-heading">Ingredients</h3>
      <ul class="ingredients-list" id="detail-ingredients"></ul>
      <h3 class="section-heading">Instructions</h3>
      <p class="instructions" id="detail-instructions"></p>
      <div style="display:flex;justify-content:flex-end;gap:8px;margin-top:20px;border-top:1px solid var(--border);padding-top:14px" id="detail-actions"></div>
    </div>
  </div>
</div>

<!-- Add / Edit modal -->
<div class="overlay" id="form-overlay" onclick="if(event.target===this)closeForm()">
  <div class="modal">
    <div class="modal-body">
      <div class="modal-header">
        <h2 class="modal-title" id="form-title">Add Recipe</h2>
        <button class="modal-close" onclick="closeForm()">✕</button>
      </div>
      <div class="form-grid">
        <div class="form-group full"><label>Recipe Name *</label><input type="text" id="f-name" placeholder="e.g. Spaghetti Carbonara"/></div>
        <div class="form-group"><label>Category</label>
          <select id="f-category"><option>Breakfast</option><option>Lunch</option><option selected>Dinner</option><option>Dessert</option><option>Snack</option></select>
        </div>
        <div class="form-group"><label>Cuisine</label><input type="text" id="f-cuisine" placeholder="e.g. Italian"/></div>
        <div class="form-group"><label>Prep Time (min)</label><input type="number" id="f-prep" min="0" value="10"/></div>
        <div class="form-group"><label>Cook Time (min)</label><input type="number" id="f-cook" min="0" value="20"/></div>
        <div class="form-group"><label>Servings</label><input type="number" id="f-servings" min="1" value="4"/></div>
        <div class="form-group"><label>Difficulty</label>
          <select id="f-difficulty"><option>Easy</option><option selected>Medium</option><option>Hard</option></select>
        </div>
        <div class="form-group full"><label>Image URL (optional)</label><input type="text" id="f-image" placeholder="https://…"/></div>
        <div class="form-group full"><label>Description</label><textarea id="f-desc" placeholder="Short description…"></textarea></div>
        <div class="form-group full"><label>Ingredients (comma-separated)</label><textarea id="f-ingredients" placeholder="flour, eggs, milk…"></textarea></div>
        <div class="form-group full"><label>Instructions</label><textarea id="f-instructions" style="min-height:120px" placeholder="Step by step…"></textarea></div>
      </div>
      <div class="form-actions">
        <button class="btn btn-sm" style="border:1px solid var(--border);background:transparent;color:var(--ink)" onclick="closeForm()">Cancel</button>
        <button class="btn btn-primary" onclick="submitForm()">Save Recipe</button>
      </div>
    </div>
  </div>
</div>

<div id="toast-container"></div>

<script>
  const API='/api/recipes';
  let editingId=null, quickMode=false;
  const EMOJI={Breakfast:'🥞',Lunch:'🥗',Dinner:'🍽️',Dessert:'🍰',Snack:'🥨',Italian:'🍝',Mexican:'🌮',Indian:'🍛',Chinese:'🥡',French:'🥐',Greek:'🫒',Japanese:'🍜',American:'🍔',DEFAULT:'🍳'};
  const em=r=>EMOJI[r.category]||EMOJI[r.cuisine]||EMOJI.DEFAULT;

  document.addEventListener('DOMContentLoaded',async()=>{
    await loadMeta(); await loadRecipes();
    document.getElementById('search-input').addEventListener('keydown',e=>{if(e.key==='Enter')handleSearch();});
  });

  async function api(url,opts={}){
    const r=await fetch(url,{headers:{'Content-Type':'application/json'},...opts});
    if(!r.ok)throw new Error('HTTP '+r.status);
    return r.status===204?null:r.json();
  }

  async function loadMeta(){
    try{
      const m=await api(API+'/meta');
      const cs=document.getElementById('filter-category');
      const cu=document.getElementById('filter-cuisine');
      m.categories.forEach(c=>{const o=document.createElement('option');o.value=o.textContent=c;cs.appendChild(o);});
      m.cuisines.forEach(c=>{const o=document.createElement('option');o.value=o.textContent=c;cu.appendChild(o);});
    }catch{}
  }

  async function loadRecipes(){
    showLoader();
    try{renderGrid(await api(API));}
    catch{showError('Could not connect. Is the server running?');}
  }

  function renderGrid(rs){
    const g=document.getElementById('recipe-grid');
    document.getElementById('result-count').textContent=rs.length===1?'1 recipe':rs.length+' recipes';
    if(!rs.length){
      g.innerHTML='<div class="empty-state"><div class="icon">🔍</div><p>No recipes found.</p></div>';return;
    }
    g.innerHTML=rs.map(r=>`
      <div class="card" onclick="openDetail(${r.id})">
        ${r.imageUrl?`<img class="card-img" src="${r.imageUrl}" alt="${r.name}" loading="lazy" onerror="this.style.display='none';this.nextElementSibling.style.display='flex'">`:``}
        <div class="card-img-placeholder" ${r.imageUrl?'style="display:none"':''}>${em(r)}</div>
        <div class="card-body">
          <div class="card-meta">
            ${r.category?`<span class="tag tag-category">${r.category}</span>`:''}
            ${r.cuisine?`<span class="tag tag-cuisine">${r.cuisine}</span>`:''}
            ${r.difficulty?`<span class="tag tag-${r.difficulty.toLowerCase()}">${r.difficulty}</span>`:''}
          </div>
          <h3 class="card-title">${r.name}</h3>
          <p class="card-desc">${r.description||''}</p>
          <div class="card-stats"><span>⏱ ${(r.prepTimeMinutes||0)+(r.cookTimeMinutes||0)} min</span><span>👤 ${r.servings} servings</span></div>
          <div class="card-actions" onclick="event.stopPropagation()">
            <button class="btn btn-primary btn-sm" onclick="openDetail(${r.id})">View</button>
            <button class="btn btn-sm" style="border:1px solid var(--border);background:transparent;color:var(--ink)" onclick="openEditModal(${r.id})">Edit</button>
            <button class="btn btn-danger btn-sm" onclick="deleteRecipe(${r.id})">Delete</button>
          </div>
        </div>
      </div>`).join('');
  }

  function showLoader(){document.getElementById('recipe-grid').innerHTML='<div class="loader"><div class="spinner"></div></div>';}

  async function handleSearch(){
    const q=document.getElementById('search-input').value.trim();
    showLoader();
    try{renderGrid(await api(API+'/search?q='+encodeURIComponent(q)));}
    catch{showError('Search failed.');}
  }

  async function handleFilter(){
    const cat=document.getElementById('filter-category').value;
    const cui=document.getElementById('filter-cuisine').value;
    const diff=document.getElementById('filter-difficulty').value;
    showLoader();
    try{renderGrid(await api(`${API}/filter?category=${encodeURIComponent(cat)}&cuisine=${encodeURIComponent(cui)}&difficulty=${encodeURIComponent(diff)}`));}
    catch{showError('Filter failed.');}
  }

  async function toggleQuick(){
    quickMode=!quickMode;
    document.getElementById('quick-30').classList.toggle('active',quickMode);
    if(quickMode){showLoader();try{renderGrid(await api(API+'/quick?maxMinutes=30'));}catch{showError('Failed.');}}
    else loadRecipes();
  }

  async function openDetail(id){
    try{
      const r=await api(API+'/'+id);
      const total=(r.prepTimeMinutes||0)+(r.cookTimeMinutes||0);
      document.getElementById('detail-img').innerHTML=r.imageUrl
        ?`<img class="modal-img" src="${r.imageUrl}" alt="${r.name}" onerror="this.outerHTML='<div class=modal-img-placeholder>${em(r)}</div>'">`
        :`<div class="modal-img-placeholder">${em(r)}</div>`;
      document.getElementById('detail-name').textContent=r.name;
      document.getElementById('detail-tags').innerHTML=[
        r.category&&`<span class="tag tag-category">${r.category}</span>`,
        r.cuisine&&`<span class="tag tag-cuisine">${r.cuisine}</span>`,
        r.difficulty&&`<span class="tag tag-${r.difficulty.toLowerCase()}">${r.difficulty}</span>`
      ].filter(Boolean).join('');
      document.getElementById('detail-desc').textContent=r.description||'';
      document.getElementById('detail-stats').innerHTML=`
        <div class="modal-stat"><div class="val">${r.prepTimeMinutes}</div><div class="lbl">Prep min</div></div>
        <div class="modal-stat"><div class="val">${r.cookTimeMinutes}</div><div class="lbl">Cook min</div></div>
        <div class="modal-stat"><div class="val">${total}</div><div class="lbl">Total min</div></div>
        <div class="modal-stat"><div class="val">${r.servings}</div><div class="lbl">Servings</div></div>`;
      document.getElementById('detail-ingredients').innerHTML=
        (r.ingredients||'').split(',').map(s=>s.trim()).filter(Boolean).map(i=>`<li>${i}</li>`).join('');
      document.getElementById('detail-instructions').textContent=r.instructions||'';
      document.getElementById('detail-actions').innerHTML=`
        <button class="btn btn-sm" style="border:1px solid var(--border);background:transparent;color:var(--ink)" onclick="closeDetail();openEditModal(${r.id})">Edit</button>
        <button class="btn btn-danger btn-sm" onclick="closeDetail();deleteRecipe(${r.id})">Delete</button>`;
      document.getElementById('detail-overlay').classList.add('open');
    }catch{showError('Failed to load recipe.');}
  }

  function closeDetail(){document.getElementById('detail-overlay').classList.remove('open');}

  function openAddModal(){editingId=null;document.getElementById('form-title').textContent='Add Recipe';clearForm();document.getElementById('form-overlay').classList.add('open');}

  async function openEditModal(id){
    try{
      const r=await api(API+'/'+id);
      editingId=id;document.getElementById('form-title').textContent='Edit Recipe';
      document.getElementById('f-name').value=r.name||'';
      document.getElementById('f-category').value=r.category||'Dinner';
      document.getElementById('f-cuisine').value=r.cuisine||'';
      document.getElementById('f-prep').value=r.prepTimeMinutes||0;
      document.getElementById('f-cook').value=r.cookTimeMinutes||0;
      document.getElementById('f-servings').value=r.servings||4;
      document.getElementById('f-difficulty').value=r.difficulty||'Easy';
      document.getElementById('f-image').value=r.imageUrl||'';
      document.getElementById('f-desc').value=r.description||'';
      document.getElementById('f-ingredients').value=r.ingredients||'';
      document.getElementById('f-instructions').value=r.instructions||'';
      document.getElementById('form-overlay').classList.add('open');
    }catch{showError('Failed to load for editing.');}
  }

  function closeForm(){document.getElementById('form-overlay').classList.remove('open');}
  function clearForm(){['f-name','f-cuisine','f-image','f-desc','f-ingredients','f-instructions'].forEach(id=>document.getElementById(id).value='');document.getElementById('f-prep').value=10;document.getElementById('f-cook').value=20;document.getElementById('f-servings').value=4;}

  async function submitForm(){
    const name=document.getElementById('f-name').value.trim();
    if(!name){showError('Recipe name is required.');return;}
    const body={name,category:document.getElementById('f-category').value,cuisine:document.getElementById('f-cuisine').value.trim(),prepTimeMinutes:parseInt(document.getElementById('f-prep').value)||0,cookTimeMinutes:parseInt(document.getElementById('f-cook').value)||0,servings:parseInt(document.getElementById('f-servings').value)||4,difficulty:document.getElementById('f-difficulty').value,imageUrl:document.getElementById('f-image').value.trim(),description:document.getElementById('f-desc').value.trim(),ingredients:document.getElementById('f-ingredients').value.trim(),instructions:document.getElementById('f-instructions').value.trim()};
    try{
      if(editingId){await api(API+'/'+editingId,{method:'PUT',body:JSON.stringify(body)});showSuccess('Recipe updated!');}
      else{await api(API,{method:'POST',body:JSON.stringify(body)});showSuccess('Recipe added!');}
      closeForm();await loadRecipes();await loadMeta();
    }catch{showError('Failed to save recipe.');}
  }

  async function deleteRecipe(id){
    if(!confirm('Delete this recipe?'))return;
    try{await api(API+'/'+id,{method:'DELETE'});showSuccess('Deleted.');await loadRecipes();}
    catch{showError('Delete failed.');}
  }

  function showToast(msg,type='success'){const t=document.createElement('div');t.className='toast toast-'+type;t.textContent=msg;document.getElementById('toast-container').appendChild(t);setTimeout(()=>t.remove(),3200);}
  function showSuccess(m){showToast(m,'success');}
  function showError(m){showToast(m,'error');}
</script>
</body>
</html>
""";
}


// ╔══════════════════════════════════════════════════════════════════════╗
// ║  7. DATA SEEDER — Pre-loads 10 recipes on startup                    ║
// ╚══════════════════════════════════════════════════════════════════════╝

@Component
class DataSeeder implements CommandLineRunner {

    private final RecipeRepository repo;
    @Autowired DataSeeder(RecipeRepository repo) { this.repo = repo; }

    @Override
    public void run(String... args) {
        if (repo.count() > 0) return;

        repo.save(new Recipe("Spaghetti Carbonara","Dinner","Italian",10,20,4,"Medium",
            "https://upload.wikimedia.org/wikipedia/commons/3/33/Fresh_made_pasta_sauce.jpg",
            "Classic Roman pasta with egg, hard cheese, cured pork, and black pepper.",
            "1. Cook spaghetti al dente.\n2. Fry guanciale until crispy.\n3. Mix eggs and Pecorino.\n4. Combine hot pasta with egg mixture off heat.\n5. Season with black pepper.",
            "spaghetti, guanciale, eggs, Pecorino Romano, black pepper, salt"));

        repo.save(new Recipe("Chicken Tikka Masala","Dinner","Indian",20,35,4,"Medium",
            "https://upload.wikimedia.org/wikipedia/commons/thumb/1/10/Easy_Chicken_Tikka_Masala.jpg/1280px-Easy_Chicken_Tikka_Masala.jpg",
            "Tender marinated chicken in a rich spiced tomato-cream sauce.",
            "1. Marinate chicken in yogurt and spices.\n2. Grill chicken.\n3. Make tomato-cream sauce.\n4. Simmer chicken in sauce 15 min.\n5. Finish with cream and cilantro.",
            "chicken breast, yogurt, tomatoes, heavy cream, onion, garlic, ginger, garam masala, cumin, coriander, turmeric, cilantro"));

        repo.save(new Recipe("Avocado Toast","Breakfast","American",5,5,2,"Easy",
            "https://upload.wikimedia.org/wikipedia/commons/1/1c/Avocado_toast_%281%29.jpg",
            "Quick nutritious toast with creamy smashed avocado.",
            "1. Toast bread.\n2. Mash avocado with lemon juice and salt.\n3. Spread on toast.\n4. Top with red pepper flakes.",
            "sourdough bread, avocado, lemon juice, salt, red pepper flakes, olive oil"));

        repo.save(new Recipe("Beef Tacos","Lunch","Mexican",10,15,4,"Easy",
            "https://upload.wikimedia.org/wikipedia/commons/7/73/001_Tacos_de_carnitas%2C_con_salsa_verde.jpg",
            "Seasoned ground beef in warm tortillas with fresh toppings.",
            "1. Brown beef with taco seasoning.\n2. Warm tortillas.\n3. Fill and top with salsa, cheese, sour cream.",
            "ground beef, taco seasoning, corn tortillas, salsa, cheddar cheese, sour cream, lettuce, tomato, lime"));

        repo.save(new Recipe("Chocolate Lava Cake","Dessert","French",15,12,4,"Hard",
            "https://upload.wikimedia.org/wikipedia/commons/thumb/b/b8/Molten_Chocolate_Lava_Cake.jpg/1280px-Molten_Chocolate_Lava_Cake.jpg",
            "Individual chocolate cakes with a warm molten centre.",
            "1. Melt chocolate and butter.\n2. Beat eggs and sugar.\n3. Fold in chocolate and flour.\n4. Bake at 220°C for 10-12 min.",
            "dark chocolate, butter, eggs, egg yolks, sugar, plain flour, cocoa powder, vanilla extract"));

        repo.save(new Recipe("Greek Salad","Lunch","Greek",10,0,4,"Easy",
            "https://upload.wikimedia.org/wikipedia/commons/8/8e/Horiatiki.jpg",
            "Fresh Mediterranean salad with vegetables, olives, and feta.",
            "1. Chop tomatoes, cucumbers, peppers.\n2. Slice red onion.\n3. Combine with olives and feta.\n4. Dress with olive oil and oregano.",
            "tomatoes, cucumber, red bell pepper, red onion, Kalamata olives, feta cheese, olive oil, oregano"));

        repo.save(new Recipe("Banana Pancakes","Breakfast","American",5,15,2,"Easy",
            "https://upload.wikimedia.org/wikipedia/commons/a/a2/Banana_pancakes.jpg",
            "Fluffy pancakes with a sweet banana twist.",
            "1. Mash ripe bananas.\n2. Mix with eggs, flour, milk, baking powder.\n3. Cook on greased griddle.\n4. Flip and cook 1 more minute.",
            "ripe bananas, eggs, plain flour, milk, baking powder, butter, maple syrup"));

        repo.save(new Recipe("Vegetable Stir Fry","Dinner","Chinese",10,10,3,"Easy",
            "https://upload.wikimedia.org/wikipedia/commons/7/70/Stir_fry_vegetables.jpg",
            "Crisp colourful vegetables in a savoury soy-ginger sauce.",
            "1. Heat wok until smoking.\n2. Add oil and aromatics.\n3. Stir-fry vegetables.\n4. Add sauce and serve over rice.",
            "broccoli, bell peppers, snap peas, carrots, mushrooms, garlic, ginger, soy sauce, sesame oil, oyster sauce"));

        repo.save(new Recipe("Margherita Pizza","Dinner","Italian",20,15,4,"Medium",
            "https://upload.wikimedia.org/wikipedia/commons/a/a3/Eq_it-na_pizza-margherita_sep2005_sml.jpg",
            "Classic Neapolitan pizza — tomato, fresh mozzarella, and basil.",
            "1. Roll out dough.\n2. Spread tomato sauce.\n3. Top with mozzarella.\n4. Bake at 250°C for 12-15 min.\n5. Finish with fresh basil.",
            "pizza dough, San Marzano tomatoes, fresh mozzarella, fresh basil, olive oil, salt"));

        repo.save(new Recipe("Miso Soup","Breakfast","Japanese",5,10,2,"Easy",
            "https://upload.wikimedia.org/wikipedia/commons/4/40/Miso_soup.jpg",
            "Warming Japanese broth with tofu, seaweed, and spring onions.",
            "1. Simmer dashi stock.\n2. Dissolve miso paste in broth.\n3. Add tofu and wakame.\n4. Garnish with spring onions.",
            "dashi stock, white miso paste, silken tofu, dried wakame seaweed, spring onions"));

        System.out.println("✅ Seeded " + repo.count() + " recipes.");
    }
}


/*
 ╔══════════════════════════════════════════════════════════════════════╗
 ║  8. pom.xml  — paste this next to RecipeFinder.java and run:         ║
 ║     mvn spring-boot:run                                              ║
 ╚══════════════════════════════════════════════════════════════════════╝

<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0
         https://maven.apache.org/xsd/maven-4.0.0.xsd">
  <modelVersion>4.0.0</modelVersion>

  <parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>3.2.0</version>
  </parent>

  <groupId>com.recipefinder</groupId>
  <artifactId>recipe-finder</artifactId>
  <version>1.0.0</version>

  <properties>
    <java.version>17</java.version>
  </properties>

  <dependencies>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-web</artifactId></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-data-jpa</artifactId></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-validation</artifactId></dependency>
    <dependency><groupId>com.h2database</groupId><artifactId>h2</artifactId><scope>runtime</scope></dependency>
  </dependencies>

  <build>
    <plugins>
      <plugin>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-maven-plugin</artifactId>
      </plugin>
    </plugins>
  </build>
</project>

*/
