# Three-Minute Project Pitch Defence

**Research Problem (0:00 – 0:40)**  
Modern buildings are full of DC-native devices—LEDs, inverter heat pumps, computers—and increasingly integrate DC solar panels and batteries. Yet our buildings still distribute 230-volt AC power, forcing repeated AC-to-DC and DC-to-AC conversions. The core question of my Master's research at Grenoble INP – ESISAR is: **under real, dynamically changing building conditions, when does DC distribution actually outperform AC, and by how much?**

**Why It Matters (0:40 – 1:15)**  
You cannot answer that fairly by assuming DC is automatically better. At 48 volts DC, high-power loads like HVAC cause severe $I^2R$ cable losses; at 380 volts DC, cable losses drop, but part-load rectifier efficiency still matters. Existing tools either model 3D building geometry without electrical distribution, or model electrical grids without dynamic room-level sensors and occupancy.

**Proposed Approach (1:15 – 2:10)**  
To bridge this gap, I built an integrated **Sweet Home 3D Java plugin** paired with a **Python AC/DC energy analysis pipeline**. From a 71.5 m² five-room apartment model in Sweet Home 3D, the plugin extracts real room, window, and lighting geometry and runs five virtual sensor types—illuminance, temperature, humidity, occupancy, and power—inside a live dashboard. Changing time of day, opening a window, or entering a room dynamically updates sensor readings and produces an identical electrical load profile that we evaluate under 230V AC, 48V DC, and 380V DC architectures.

**Expected Contribution & Results So Far (2:10 – 2:50)**  
Our prototype already demonstrates this trade-off quantitatively: on an identical 24-hour apartment load profile, 48V DC on standard wiring drops to 54.9% efficiency due to cable losses, whereas 380V DC reaches 90.8% efficiency—a 3.6% net energy savings over 230V AC at 87.5%.

**Closing Statement (2:50 – 3:00)**  
By uniting 3D smart-building modelling, dynamic virtual sensors, and fair AC/DC loss analysis in one reproducible demonstrator, this work provides a practical testbed for designing next-generation energy-efficient—and cyber-resilient—smart buildings. Thank you.
