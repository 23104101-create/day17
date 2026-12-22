package com.hexaware.learner;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class LearnerDao {
    private final DbConnectionFactory factory;
    public LearnerDao(DbConnectionFactory factory) { this.factory = factory; }

    // CREATE
    public int create(String name, String email, String course, BigDecimal progress) {
        String sql = "INSERT INTO learners(learner_name,email,course_name,progress_percent) VALUES(?,?,?,?)";
        try (Connection con = factory.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name); ps.setString(2, email); ps.setString(3, course); ps.setBigDecimal(4, progress);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
            throw new LearnerProgressException("Insert succeeded but no generated learner ID was returned.");
        } catch (SQLException e) { throw new LearnerProgressException("Unable to create learner.", e); }
    }

    // READ
    public Learner findById(int id) {
        String sql = "SELECT learner_id, learner_name, email, course_name, progress_percent, updated_at FROM learners WHERE learner_id=?";
        try (Connection con = factory.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
        } catch (SQLException e) { throw new LearnerProgressException("Unable to find learner " + id, e); }
    }

    // UPDATE
    public boolean updateProgress(int id, BigDecimal progress) {
        String sql = "UPDATE learners SET progress_percent=? WHERE learner_id=?";
        try (Connection con = factory.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setBigDecimal(1, progress); ps.setInt(2, id);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) { throw new LearnerProgressException("Unable to update learner " + id, e); }
    }

    // DELETE
    public boolean delete(int id) {
        String sql = "DELETE FROM learners WHERE learner_id=?";
        try (Connection con = factory.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) { throw new LearnerProgressException("Unable to delete learner " + id, e); }
    }

    // Task 2: read the view and map each row to a Java record.
    public List<Learner> findAllProgress() {
        String sql = "SELECT learner_id, learner_name, email, course_name, progress_percent, updated_at FROM vw_learner_progress ORDER BY learner_id";
        List<Learner> learners = new ArrayList<>();
        try (Connection con = factory.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) learners.add(map(rs));
            return learners;
        } catch (SQLException e) { throw new LearnerProgressException("Unable to read learner progress view.", e); }
    }

    private Learner map(ResultSet rs) throws SQLException {
        Timestamp timestamp = rs.getTimestamp("updated_at");
        return new Learner(rs.getInt("learner_id"), rs.getString("learner_name"),
                rs.getString("email"), rs.getString("course_name"),
                rs.getBigDecimal("progress_percent"),
                timestamp == null ? null : timestamp.toLocalDateTime());
    }

    // Task 2: batch update 500 records in one JDBC batch.
    public int batchUpdateProgress(List<Integer> ids, BigDecimal progress) {
        String sql = "UPDATE learners SET progress_percent=? WHERE learner_id=?";
        try (Connection con = factory.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            con.setAutoCommit(false);
            try {
                for (int id : ids) {
                    ps.setBigDecimal(1, progress);
                    ps.setInt(2, id);
                    ps.addBatch();
                }
                int[] counts = ps.executeBatch();
                con.commit();
                int total = 0;
                for (int count : counts) if (count > 0 || count == Statement.SUCCESS_NO_INFO) total++;
                return total;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        } catch (SQLException e) { throw new LearnerProgressException("Batch update failed; transaction rolled back.", e); }
    }

    // Used by concurrency example: every task calls DAO, which borrows its own connection.
    public Learner loadWithRetry(int id, int attempts) {
        SQLException last = null;
        for (int attempt = 1; attempt <= attempts; attempt++) {
            try { return findById(id); }
            catch (LearnerProgressException ex) {
                if (ex.getCause() instanceof SQLTimeoutException || ex.getCause() instanceof SQLTransientException) {
                    last = (SQLException) ex.getCause();
                    try { Thread.sleep(200L * attempt); }
                    catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                        throw new LearnerProgressException("Learner load interrupted.", interrupted);
                    }
                } else throw ex;
            }
        }
        throw new LearnerProgressException("Database timed out after " + attempts + " attempts.", last);
    }
}
