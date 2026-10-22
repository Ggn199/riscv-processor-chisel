package RISCV.implementation.RV32B

import chisel3._
import chisel3.util._
import RISCV.interfaces.generic.AbstractExecutionUnit
import RISCV.model
import RISCV.model._
import bitmanipulation.AbstractGeneralizedReverser
import bitmanipulation.AbstractShuffler
import bitmanipulation.AbstractSequentialRotater

class BitPermutationUnit(
    genGeneralizedReverser: () => AbstractGeneralizedReverser,
    genShuffler: () => AbstractShuffler,
    genRotater: () => AbstractSequentialRotater
) extends AbstractExecutionUnit(InstructionSets.BitPerm) {

  io.misa := "b01__0000__0_00000_00000_00000_00000_00010".U

  val generalizedReverser = Module(genGeneralizedReverser())
  val shuffler = Module(genShuffler())
  val rotater = Module(genRotater())

  val stalled = WireInit(STALL_REASON.NO_STALL)
  val was_stalled = RegInit(STALL_REASON.NO_STALL)
  when(~io_reset.rst_n) {
    was_stalled := STALL_REASON.NO_STALL
  } .otherwise {
    was_stalled := stalled
  }

  io.stall := stalled

  io_data.data_be := 0.U
  io_data.data_wdata := 0.U
  io_data.data_addr := 0.U
  io_data.data_req := false.B
  io_data.data_we := false.B

  //io_reset <> DontCare

  // no idea what trap is, again copied from RV32I
  io_trap.trap_valid := false.B
  io_trap.trap_reason := TRAP_REASON.NONE

  io_reg.reg_rs1 := io.instr(19, 15)
  io_reg.reg_rs2 := Mux(instr_type === RISCV_TYPE.rori ||
                        instr_type === RISCV_TYPE.grevi ||
                        instr_type === RISCV_TYPE.shfli ||
                        instr_type === RISCV_TYPE.unshfli,
                        0.U,
                        io.instr(24, 20)
                        )

  io_reg.reg_rd := io.instr(11, 7)
  io_reg.reg_write_en := false.B

  //for now
  io_reg.reg_write_data := 0.U

  generalizedReverser.io.input := 0.U
  generalizedReverser.io.pattern := 0.U
  shuffler.io.input := 0.U
  shuffler.io.pattern := 0.U
  shuffler.io.unshuffle := 0.U
  rotater.io.input := 0.U
  rotater.io.shamt := 0.U
  rotater.io.start := false.B
  io_pc.pc_we := false.B
  io_pc.pc_wdata := 0.U

  when(was_stalled === STALL_REASON.EXECUTION_UNIT){
    // I CANT BELIEVE THAT THIS ONE LINE WAS THE FIX!!!
    // I WAS THINKING THE WHOLE TIME THAT STALL IS A REGISTER SO IT STORES THE VALUE UNTIL I CHANGE IT
    // BUT IT IS JUST A SIMPLE WIRE !!!!
    stalled := STALL_REASON.EXECUTION_UNIT
    when(rotater.io.done) {
      stalled := STALL_REASON.NO_STALL
      io_reg.reg_write_en := true.B
      io_reg.reg_write_data := Mux(instr_type === RISCV_TYPE.rol, Reverse(rotater.io.result.asUInt), rotater.io.result)
    }
  }.otherwise {
    switch(instr_type) {
      is(RISCV_TYPE.ror) {
        //io_reg.reg_rs2 := io.instr(24, 20)
        stalled := STALL_REASON.EXECUTION_UNIT
        io_reg.reg_write_en := false.B
        rotater.io.input := io_reg.reg_read_data1
        rotater.io.shamt := io_reg.reg_read_data2(4, 0)
        rotater.io.start := true.B
        io_reg.reg_rd := io.instr(11,7)
      }
      is(RISCV_TYPE.rori) {
        //io_reg.reg_rs2 := 0.U
        stalled := STALL_REASON.EXECUTION_UNIT
        io_reg.reg_write_en := false.B
        rotater.io.input := io_reg.reg_read_data1
        rotater.io.shamt := io.instr(24, 20)
        rotater.io.start := true.B
        io_reg.reg_rd := io.instr(11,7)
      }
      is(RISCV_TYPE.shfl) {
        //io_reg.reg_rs2 := io.instr(24, 20)
        io_reg.reg_write_en := true.B
        shuffler.io.input := io_reg.reg_read_data1
        shuffler.io.pattern := io_reg.reg_read_data2(3, 0)
        shuffler.io.unshuffle := 0.U
        io_reg.reg_write_data := shuffler.io.result
      }
      is(RISCV_TYPE.unshfl) {
        //io_reg.reg_rs2 := io.instr(24, 20)
        io_reg.reg_write_en := true.B
        shuffler.io.input := io_reg.reg_read_data1
        shuffler.io.pattern := io_reg.reg_read_data2(3, 0)
        shuffler.io.unshuffle := 1.U
        io_reg.reg_write_data := shuffler.io.result
      }
      is(RISCV_TYPE.grev) {
        //io_reg.reg_rs2 := io.instr(24, 20)
        io_reg.reg_write_en := true.B
        generalizedReverser.io.input := io_reg.reg_read_data1
        generalizedReverser.io.pattern := io_reg.reg_read_data2(4, 0)
        io_reg.reg_write_data := generalizedReverser.io.result
      }
      is(RISCV_TYPE.rol) {
        //io_reg.reg_rs2 := io.instr(24, 20)
        stalled := STALL_REASON.EXECUTION_UNIT
        io_reg.reg_write_en := false.B
        rotater.io.input := Reverse(io_reg.reg_read_data1)
        rotater.io.shamt := io_reg.reg_read_data2(4, 0)
        rotater.io.start := true.B
        io_reg.reg_rd := io.instr(11,7)
      }
      is(RISCV_TYPE.shfli) {
        //io_reg.reg_rs2 := 0.U
        io_reg.reg_write_en := true.B
        shuffler.io.input := io_reg.reg_read_data1
        shuffler.io.pattern := io.instr(25, 20)
        shuffler.io.unshuffle := 0.U
        io_reg.reg_write_data := shuffler.io.result
      }
      is(RISCV_TYPE.unshfli) {
        //io_reg.reg_rs2 := 0.U
        io_reg.reg_write_en := true.B
        shuffler.io.input := io_reg.reg_read_data1
        shuffler.io.pattern := io.instr(25, 20)
        shuffler.io.unshuffle := 1.U
        io_reg.reg_write_data := shuffler.io.result
      }
      is(RISCV_TYPE.grevi) {
        //io_reg.reg_rs2 := 0.U
        io_reg.reg_write_en := true.B
        generalizedReverser.io.input := io_reg.reg_read_data1
        generalizedReverser.io.pattern := io.instr(26, 20)
        io_reg.reg_write_data := generalizedReverser.io.result
      }
    }
  }
  io_pc.pc_we := (stalled === STALL_REASON.NO_STALL)
  io_pc.pc_wdata := io_pc.pc + 4.U

}
