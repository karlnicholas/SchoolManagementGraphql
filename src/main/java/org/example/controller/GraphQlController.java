package org.example.controller;

import org.example.model.*;
import org.example.repository.*;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.BatchMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Controller;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.function.Tuple2;
import reactor.util.function.Tuples;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Controller
public class GraphQlController {

  private final SchoolRepository schoolRepository;
  private final CourseRepository courseRepository;
  private final InstructorRepository instructorRepository;
  private final StudentRepository studentRepository;
  private final DatabaseClient databaseClient;

  public GraphQlController(SchoolRepository schoolRepository, CourseRepository courseRepository,
                           InstructorRepository instructorRepository, StudentRepository studentRepository,
                           DatabaseClient databaseClient) {
    this.schoolRepository = schoolRepository;
    this.courseRepository = courseRepository;
    this.instructorRepository = instructorRepository;
    this.studentRepository = studentRepository;
    this.databaseClient = databaseClient;
  }

  // ==========================================
  // Root Queries
  // ==========================================
  @QueryMapping public Mono<School> school(@Argument Long id) { return schoolRepository.findById(id); }
  @QueryMapping public Flux<School> schools() { return schoolRepository.findAll(); }

  @QueryMapping public Mono<Course> course(@Argument Long id) { return courseRepository.findById(id); }
  @QueryMapping public Flux<Course> courses() { return courseRepository.findAll(); }

  @QueryMapping public Mono<Instructor> instructor(@Argument Long id) { return instructorRepository.findById(id); }
  @QueryMapping public Flux<Instructor> instructors() { return instructorRepository.findAll(); }

  @QueryMapping public Mono<Student> student(@Argument Long id) { return studentRepository.findById(id); }
  @QueryMapping public Flux<Student> students() { return studentRepository.findAll(); }


  // ==========================================
  // N:1 Batch Mappings (Many Children -> One Parent)
  // ==========================================

  @BatchMapping(typeName = "Course", field = "school")
  public Mono<Map<Course, School>> courseSchool(List<Course> courses) {
    return resolveSchoolForEntities(courses, Course::getSchoolId);
  }

  @BatchMapping(typeName = "Course", field = "instructor")
  public Mono<Map<Course, Instructor>> courseInstructor(List<Course> courses) {
    List<Long> instructorIds = courses.stream().map(Course::getInstructorId).filter(Objects::nonNull).distinct().toList();
    return instructorRepository.findAllById(instructorIds)
        .collectMap(Instructor::getId)
        .map(instructorMap -> courses.stream()
            .filter(c -> c.getInstructorId() != null && instructorMap.containsKey(c.getInstructorId()))
            .collect(Collectors.toMap(c -> c, c -> instructorMap.get(c.getInstructorId()))));
  }

  @BatchMapping(typeName = "Instructor", field = "school")
  public Mono<Map<Instructor, School>> instructorSchool(List<Instructor> instructors) {
    return resolveSchoolForEntities(instructors, Instructor::getSchoolId);
  }

  @BatchMapping(typeName = "Student", field = "school")
  public Mono<Map<Student, School>> studentSchool(List<Student> students) {
    return resolveSchoolForEntities(students, Student::getSchoolId);
  }

  // Helper for N:1 School resolution
  private <T> Mono<Map<T, School>> resolveSchoolForEntities(List<T> entities, java.util.function.Function<T, Long> schoolIdExtractor) {
    List<Long> schoolIds = entities.stream().map(schoolIdExtractor).filter(Objects::nonNull).distinct().toList();
    return schoolRepository.findAllById(schoolIds)
        .collectMap(School::getId)
        .map(schoolMap -> entities.stream()
            .filter(e -> schoolIdExtractor.apply(e) != null && schoolMap.containsKey(schoolIdExtractor.apply(e)))
            .collect(Collectors.toMap(e -> e, e -> schoolMap.get(schoolIdExtractor.apply(e)))));
  }


  // ==========================================
  // 1:N Batch Mappings (One Parent -> Many Children)
  // ==========================================

  @BatchMapping(typeName = "School", field = "courses")
  public Mono<Map<School, List<Course>>> schoolCourses(List<School> schools) {
    List<Long> schoolIds = schools.stream().map(School::getId).toList();
    return courseRepository.findAllBySchoolIdIn(schoolIds)
        .collectMultimap(Course::getSchoolId)
        .map(courseMap -> schools.stream().collect(Collectors.toMap(
            s -> s, s -> (List<Course>) courseMap.getOrDefault(s.getId(), Collections.emptyList())
        )));
  }

  @BatchMapping(typeName = "School", field = "instructors")
  public Mono<Map<School, List<Instructor>>> schoolInstructors(List<School> schools) {
    List<Long> schoolIds = schools.stream().map(School::getId).toList();
    return instructorRepository.findAllBySchoolIdIn(schoolIds)
        .collectMultimap(Instructor::getSchoolId)
        .map(instructorMap -> schools.stream().collect(Collectors.toMap(
            s -> s, s -> (List<Instructor>) instructorMap.getOrDefault(s.getId(), Collections.emptyList())
        )));
  }

  @BatchMapping(typeName = "School", field = "students")
  public Mono<Map<School, List<Student>>> schoolStudents(List<School> schools) {
    List<Long> schoolIds = schools.stream().map(School::getId).toList();
    return studentRepository.findAllBySchoolIdIn(schoolIds)
        .collectMultimap(Student::getSchoolId)
        .map(studentMap -> schools.stream().collect(Collectors.toMap(
            s -> s, s -> (List<Student>) studentMap.getOrDefault(s.getId(), Collections.emptyList())
        )));
  }

  @BatchMapping(typeName = "Instructor", field = "courses")
  public Mono<Map<Instructor, List<Course>>> instructorCourses(List<Instructor> instructors) {
    List<Long> instructorIds = instructors.stream().map(Instructor::getId).toList();
    return courseRepository.findAllByInstructorIdIn(instructorIds)
        .collectMultimap(Course::getInstructorId)
        .map(courseMap -> instructors.stream().collect(Collectors.toMap(
            i -> i, i -> (List<Course>) courseMap.getOrDefault(i.getId(), Collections.emptyList())
        )));
  }

  // ==========================================
  // N:M Batch Mappings (Custom Joins via DatabaseClient)
  // ==========================================

  @BatchMapping(typeName = "Course", field = "students")
  public Mono<Map<Course, List<Student>>> courseStudents(List<Course> courses) {
    List<Long> courseIds = courses.stream().map(Course::getId).toList();
    if (courseIds.isEmpty()) return Mono.just(Collections.emptyMap());

    String sql = """
            SELECT s.id, s.name, s.school_id, sc.course_id 
            FROM student s 
            JOIN student_course sc ON s.id = sc.student_id 
            WHERE sc.course_id IN (:courseIds)
            """;

    return databaseClient.sql(sql)
        .bind("courseIds", courseIds)
        .map((row, metadata) -> {
          Student student = new Student(
              row.get("id", Long.class),
              row.get("name", String.class),
              row.get("school_id", Long.class),
              null, null
          );
          return Tuples.of(row.get("course_id", Long.class), student);
        })
        .all()
        .collectMultimap(Tuple2::getT1, Tuple2::getT2)
        .map(studentMap -> courses.stream().collect(Collectors.toMap(
            c -> c, c -> (List<Student>) studentMap.getOrDefault(c.getId(), Collections.emptyList())
        )));
  }

  @BatchMapping(typeName = "Student", field = "courses")
  public Mono<Map<Student, List<Course>>> studentCourses(List<Student> students) {
    List<Long> studentIds = students.stream().map(Student::getId).toList();
    if (studentIds.isEmpty()) return Mono.just(Collections.emptyMap());

    String sql = """
            SELECT c.id, c.name, c.school_id, c.instructor_id, sc.student_id 
            FROM course c 
            JOIN student_course sc ON c.id = sc.course_id 
            WHERE sc.student_id IN (:studentIds)
            """;

    return databaseClient.sql(sql)
        .bind("studentIds", studentIds)
        .map((row, metadata) -> {
          Course course = new Course(
              row.get("id", Long.class),
              row.get("name", String.class),
              row.get("school_id", Long.class),
              row.get("instructor_id", Long.class),
              null, null, null
          );
          return Tuples.of(row.get("student_id", Long.class), course);
        })
        .all()
        .collectMultimap(Tuple2::getT1, Tuple2::getT2)
        .map(courseMap -> students.stream().collect(Collectors.toMap(
            s -> s, s -> (List<Course>) courseMap.getOrDefault(s.getId(), Collections.emptyList())
        )));
  }
}