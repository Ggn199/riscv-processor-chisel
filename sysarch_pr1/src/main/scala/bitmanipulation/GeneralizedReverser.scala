package bitmanipulation

import chisel3._
import chisel3.util._

abstract class AbstractGeneralizedReverser(bitWidth: Int) extends Module {
  val io = IO(new Bundle {
    val input = Input(UInt(bitWidth.W))
    val pattern = Input(UInt(log2Ceil(bitWidth).W))
    val result = Output(UInt(bitWidth.W))
  })
}

class GeneralizedReverser(bitWidth: Int)
  extends AbstractGeneralizedReverser(bitWidth) {
  // an array that keeps track of each stage, has Wires as its elements
  val stages = Array.fill(log2Ceil(bitWidth) + 1)(Wire(Vec(bitWidth, Bool())))
  for (i <- 0 until bitWidth) {
    stages(0)(i) := io.input(i)
  }


  for (i <- 0 until log2Ceil(bitWidth)) {
    // res = pow(i, 2), since we have to swap bit groups of size pow(i, 2) (for example
    // if i = 2 then 1100 0101 will be 0101 1100)
    val indx = 1 << i
    // analyse groups of bits of length 2 * pow(i, 2), for example for i = 2 and input 1001 0110
    // 1001 should be analysed together and possibly swaped to 0110 same goes for 0110
    for (j <- 0 until bitWidth by 2 * indx) {
      for (k <- 0 until indx) {
        when((io.pattern & indx.U) =/= 0.U) {
          // if pattern(i) != 0 then next stage is different
          stages(i + 1)(j + k) := stages(i)(j + indx + k)
          stages(i + 1)(j + indx + k) := stages(i)(j + k)
        }.otherwise {
          // if 0 then next stage is similar to last stage(for example stage three of pattern 1011 is the same as stage 2)
          stages(i + 1)(j + k) := stages(i)(j + k)
          stages(i + 1)(j + indx + k) := stages(i)(j + indx + k)
        }
      }
    }
  }
  // connect the wire of the last stage to the result
  io.result := stages(log2Ceil(bitWidth)).asUInt

}
