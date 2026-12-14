require("dotenv").config();

const express = require("express");
const cors = require("cors");

const {
  connectDatabase,
  getPool,
  closeDatabase,
} = require("./config/database");

const app = express();

app.use(cors());
app.use(express.json());

app.get("/api/health", (req, res) => {
  res.json({
    success: true,
    message: "IT Procurement Tracker API berjalan.",
  });
});

app.get("/api/health/database", async (req, res) => {
  let connection;

  try {
    connection = await getPool().getConnection();

    const result = await connection.execute(`
      SELECT
        USER AS DATABASE_USER,
        SYS_CONTEXT('USERENV', 'CON_NAME') AS CONTAINER_NAME
      FROM DUAL
    `);

    res.json({
      success: true,
      message: "Koneksi Oracle berhasil.",
      database: {
        user: result.rows[0][0],
        container: result.rows[0][1],
      },
    });
  } catch (error) {
    console.error("Database health check error:", error);

    res.status(500).json({
      success: false,
      message: "Koneksi Oracle gagal.",
      error: error.message,
    });
  } finally {
    if (connection) {
      await connection.close();
    }
  }
});

const PORT = process.env.PORT || 3001;

async function startServer() {
  try {
    await connectDatabase();

    app.listen(PORT, () => {
      console.log(`Server berjalan di http://localhost:${PORT}`);
    });
  } catch (error) {
    console.error("Server gagal dijalankan:", error.message);
    process.exit(1);
  }
}

async function shutdown() {
  console.log("Menutup server...");

  try {
    await closeDatabase();
    process.exit(0);
  } catch (error) {
    console.error(error);
    process.exit(1);
  }
}

process.on("SIGINT", shutdown);
process.on("SIGTERM", shutdown);

startServer();
